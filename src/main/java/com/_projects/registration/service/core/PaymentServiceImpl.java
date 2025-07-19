package com._projects.registration.service.core;

import com._projects.registration.model.core.CandidateApplication;
import com._projects.registration.model.core.Payment;
import com._projects.registration.model.core.StepRegistration;
import com._projects.registration.model.security.User;
import com._projects.registration.repository.core.CandidateApplicationRepository;
import com._projects.registration.repository.core.PaymentRepository;
import com._projects.registration.repository.core.SessionRepository;
import com._projects.registration.exceptions.ApiException;
import com._projects.registration.dto.core.PaymentDTO;
import com._projects.registration.dto.core.PaymentDetailDTO;
import com.stripe.Stripe;
import com.stripe.model.checkout.Session;
import com.stripe.param.checkout.SessionCreateParams;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import com._projects.registration.service.audit.AuditLogService;
import com._projects.registration.dto.audit.AuditLogRequestDTO;
import com._projects.registration.model.audit.ActionType;
import com._projects.registration.service.email.EmailService;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentServiceImpl implements PaymentService {
    private final PaymentRepository paymentRepo;
    private final CandidateApplicationRepository applicationRepo;
    private final SessionRepository sessionRepo;
    private final AuditLogService auditLogService;
    private final EmailService emailService;
    
    @Value("${stripe.api.key}")
    private String stripeApiKey;
    
    @Value("${stripe.payment.amount}")
    private Long paymentAmount;
    
    @Value("${stripe.payment.currency}")
    private String currency;
    
    @Value("${stripe.success.url}")
    private String stripeSuccessUrl;
    
    @Value("${stripe.cancel.url}")
    private String stripeCancelUrl;


    private com._projects.registration.model.core.Session getCurrentActiveSession() {
        java.time.LocalDate today = java.time.LocalDate.now();
        java.util.List<com._projects.registration.model.core.Session> activeSessions = 
            sessionRepo.findByStartDateLessThanEqualAndEndDateGreaterThanEqual(today, today);
        
        if (activeSessions.isEmpty()) {
            throw new ApiException("No active session found", HttpStatus.NOT_FOUND, null);
        }
        
        return activeSessions.get(0);
    }


    @Override
    public String createPaymentSession(Long userId) {
        // Get the registration fee for the user's session
        Long sessionFee = getSessionRegistrationFee(userId);
        
        // Get the current active session
        com._projects.registration.model.core.Session currentSession = getCurrentActiveSession();
        
        // Check if user already has a completed payment for this session
        Optional<Payment> existingCompletedPayment = paymentRepo.findCompletedPaymentByUserIdAndSessionId(userId, currentSession.getId());
        if (existingCompletedPayment.isPresent()) {
            throw new ApiException("Payment already completed for the current session", HttpStatus.CONFLICT, null);
        }
        
        // Delegate to the overloaded method that accepts a custom amount
        return createPaymentSessionWithAmount(userId, sessionFee, currentSession.getId());
    }


    public String createPaymentSessionWithAmount(Long userId, Long customAmount) {
        // Get the current active session
        com._projects.registration.model.core.Session activeSession = getCurrentActiveSession();
        
        return createPaymentSessionWithAmount(userId, customAmount, activeSession.getId());
    }
    

    public String createPaymentSessionWithAmount(Long userId, Long customAmount, Long sessionId) {
        Stripe.apiKey = stripeApiKey;
        
        CandidateApplication app = applicationRepo.findByUserId(userId)
            .orElseThrow(() -> new ApiException("Application not found", HttpStatus.NOT_FOUND, null));
            
        // Validate application status is APPROVED
        if (app.getApplicationStatus() != com._projects.registration.model.core.enums.ApplicationStatus.APPROVED) {
            throw new ApiException("Payment not allowed: Application must be APPROVED before payment", HttpStatus.FORBIDDEN, null);
        }
        
        // Get the session
        com._projects.registration.model.core.Session session = sessionRepo.findById(sessionId)
            .orElseThrow(() -> new ApiException("Session not found", HttpStatus.NOT_FOUND, null));
            
        // Check if payment already exists for this session
        Optional<Payment> existingPaymentOpt = paymentRepo.findByUserIdAndSessionId(userId, sessionId);
        if (existingPaymentOpt.isPresent()) {
            Payment existingPayment = existingPaymentOpt.get();
            if ("completed".equals(existingPayment.getStatus())) {
                throw new ApiException("Payment already completed for this session", HttpStatus.CONFLICT, null);
            }
            if ("pending".equals(existingPayment.getStatus())) {
                throw new ApiException("Payment session already exists for this session", HttpStatus.CONFLICT, null);
            }
        }
        
        Long sessionFee = getSessionRegistrationFee(userId);
        
        // Validate that the payment amount matches the session fee
        if (customAmount != null && !customAmount.equals(sessionFee)) {
            throw new ApiException("Payment amount must match the session registration fee: " + sessionFee, HttpStatus.BAD_REQUEST, null);
        }
        
        Long finalAmount = sessionFee; // Always use the session fee
        
        try {
            SessionCreateParams params = SessionCreateParams.builder()
                .setMode(SessionCreateParams.Mode.PAYMENT)
                .setSuccessUrl(stripeSuccessUrl)
                .setCancelUrl(stripeCancelUrl)
                .addLineItem(SessionCreateParams.LineItem.builder()
                    .setQuantity(1L)
                    .setPriceData(SessionCreateParams.LineItem.PriceData.builder()
                        .setCurrency(currency)
                        .setUnitAmount(finalAmount)
                        .setProductData(SessionCreateParams.LineItem.PriceData.ProductData.builder()
                            .setName("Registration Fee")
                            .build())
                        .build())
                    .build())
                .build();
            
            Session stripeSession = Session.create(params);
            
            Payment payment = new Payment();
            payment.setApplication(app);
            payment.setSession(this.sessionRepo.findById(sessionId).orElse(null));
            payment.setStripeSessionId(stripeSession.getId());
            payment.setAmount(finalAmount);
            payment.setCurrency(currency);
            payment.setStatus("pending");
            payment.setCreatedDate(LocalDateTime.now());
            paymentRepo.save(payment);
            
            return stripeSession.getUrl();
        } catch (Exception e) {
            throw new ApiException("Payment session creation failed", HttpStatus.INTERNAL_SERVER_ERROR, e.getMessage());
        }
    }

    @Override
    public void handlePaymentSuccess(String sessionId) {
        Payment payment = paymentRepo.findByStripeSessionId(sessionId)
            .orElseThrow(() -> new ApiException("Payment not found", HttpStatus.NOT_FOUND, null));
        
        // Check if payment is already completed (idempotence)
        if ("completed".equals(payment.getStatus())) {
            log.info("Payment already marked as completed for session: {}", sessionId);
            return;
        }
        
        payment.setStatus("completed");
        payment.setPaidDate(LocalDateTime.now());
        paymentRepo.save(payment);
        
        log.info("Payment completed for session: {}", sessionId);
        // Audit log
        try {
            CandidateApplication app = payment.getApplication();
            Long userId = app != null && app.getUser() != null ? app.getUser().getId() : null;
            String userRole = app != null && app.getUser() != null && app.getUser().getRole() != null ? app.getUser().getRole().name() : null;
            AuditLogRequestDTO logDto = new AuditLogRequestDTO();
            logDto.setUserId(userId);
            logDto.setUserRole(userRole);
            logDto.setActionType(ActionType.PAYMENT);
            logDto.setTarget("Payment");
            logDto.setTargetId(payment.getId());
            logDto.setSuccess(true);
            logDto.setDetails("Payment completed for session: " + sessionId);
            auditLogService.log(logDto);
        } catch (Exception e) {
            log.error("Error logging payment audit: {}", e.getMessage(), e);
        }
        // Envoi d'un email de confirmation à l'étudiant (candidat)
        CandidateApplication app = payment.getApplication();
        if (app != null && app.getUser() != null && app.getUser().getEmail() != null) {
            String subject = "Confirmation de paiement pour " + payment.getApplication().getUser().getFirstName() + " " + payment.getApplication().getUser().getLastName();
            String body = "Votre paiement a été reçu avec succès. Merci pour votre inscription." + payment.getApplication().getApplicationStatus();
    
            try {
                emailService.sendEmail(app.getUser().getEmail(), subject, body);
            } catch (Exception e) {
                log.error("Erreur lors de l'envoi de l'email de confirmation au candidat ({}): {}", app.getUser().getEmail(), e.getMessage());
                // Optionnel : notifier un admin, loguer pour retry, etc.
            }
        }
    }

    @Override
    public boolean isPaymentCompleted(Long userId) {
        try {
            // Get the current active session
            com._projects.registration.model.core.Session activeSession = getCurrentActiveSession();
            return isPaymentCompletedForSession(userId, activeSession.getId());
        } catch (ApiException e) {
            // If no active session is found, payment can't be completed
            return false;
        }
    }
    

    public boolean isPaymentCompletedForSession(Long userId, Long sessionId) {
        return paymentRepo.findCompletedPaymentByUserIdAndSessionId(userId, sessionId).isPresent();
    }

    @Override
    public PaymentDTO getPaymentByUserId(Long userId) {
        Payment payment = paymentRepo.findByApplicationUserId(userId)
            .orElseThrow(() -> new ApiException("No payment found for user", HttpStatus.NOT_FOUND, null));
        
        return new PaymentDTO(
            payment.getId(),
            payment.getStripeSessionId(),
            payment.getStripePaymentIntentId(),
            payment.getAmount(),
            payment.getCurrency(),
            payment.getStatus(),
            payment.getCreatedDate(),
            payment.getPaidDate()
        );
    }

    // La méthode deletePaymentByUserId a été retirée car elle n'est plus nécessaire
    // avec la nouvelle gestion des paiements par session qui permet de conserver
    // l'historique complet des paiements

    @Override
    public Long getSessionRegistrationFee(Long userId) {
        CandidateApplication app = applicationRepo.findByUserId(userId).orElse(null);
        
        // If user has application with session, use that fee
        if (app != null && app.getSession() != null) {
            return app.getSession().getRegistrationFee().longValue();
        }
        
        // Check for current active session
        try {
            com._projects.registration.model.core.Session activeSession = getCurrentActiveSession();
            return activeSession.getRegistrationFee().longValue();
        } catch (ApiException e) {
            // Continue to the exception below
        }
        
        // No active session - throw exception to indicate admin must create session first
        throw new ApiException("No active registration session found. Admin must create an active session with registration fee.", HttpStatus.NOT_FOUND, null);
    }
    
    @Override
    public List<PaymentDTO> getAllPaymentsByUserId(Long userId) {
        // Check if application exists
        applicationRepo.findByUserId(userId)
            .orElseThrow(() -> new ApiException("Application not found", HttpStatus.NOT_FOUND, null));
            
        List<Payment> payments = paymentRepo.findAllPaymentsByUserId(userId);
        
        return payments.stream()
            .map(payment -> new PaymentDTO(
                payment.getId(),
                payment.getStripeSessionId(),
                payment.getStripePaymentIntentId(),
                payment.getAmount(),
                payment.getCurrency(),
                payment.getStatus(),
                payment.getCreatedDate(),
                payment.getPaidDate()
            ))
            .collect(java.util.stream.Collectors.toList());
    }
    
    @Override
    public PaymentDTO getPaymentById(Long paymentId) {
        Payment payment = paymentRepo.findById(paymentId)
            .orElseThrow(() -> new ApiException("Payment not found", HttpStatus.NOT_FOUND, null));
            
        return new PaymentDTO(
            payment.getId(),
            payment.getStripeSessionId(),
            payment.getStripePaymentIntentId(),
            payment.getAmount(),
            payment.getCurrency(),
            payment.getStatus(),
            payment.getCreatedDate(),
            payment.getPaidDate()
        );
    }
    
    @Override
    public PaymentDetailDTO getPaymentDetailById(Long paymentId) {
        Payment payment = paymentRepo.findById(paymentId)
            .orElseThrow(() -> new ApiException("Payment not found", HttpStatus.NOT_FOUND, null));
        
        // Get user information from the application
        Map<String, Object> userInfo = new HashMap<>();
        try {
            CandidateApplication app = payment.getApplication();
            if (app != null && app.getUser() != null) {
                // Add basic user info
                User user = app.getUser();
                userInfo.put("firstName", user.getFirstName());
                userInfo.put("lastName", user.getLastName());
                userInfo.put("email", user.getEmail());
                
                // Try to get additional info from step 1 if available
                for (StepRegistration step : app.getSteps()) {
                    if (step.getStepNumber() == 1 && step.getData() != null) {
                        try {
                            // Parse the JSON data manually without using objectMapper
                            String data = step.getData();
                            // Simple parsing for common fields
                            if (data.contains("\"gender\":")) {
                                int start = data.indexOf("\"gender\":") + 10;
                                int end = data.indexOf("\"", start);
                                if (start > 0 && end > start) {
                                    userInfo.put("gender", data.substring(start, end));
                                }
                            }
                            if (data.contains("\"birthDate\":")) {
                                int start = data.indexOf("\"birthDate\":") + 13;
                                int end = data.indexOf("\"", start);
                                if (start > 0 && end > start) {
                                    userInfo.put("birthDate", data.substring(start, end));
                                }
                            }
                            if (data.contains("\"nationality\":")) {
                                int start = data.indexOf("\"nationality\":") + 15;
                                int end = data.indexOf("\"", start);
                                if (start > 0 && end > start) {
                                    userInfo.put("nationality", data.substring(start, end));
                                }
                            }
                        } catch (Exception e) {
                            log.error("Error parsing step data for user: {}", user.getId(), e);
                        }
                        break;
                    }
                }
            }
        } catch (Exception e) {
            log.error("Error retrieving user information for payment: {}", paymentId, e);
        }
        
        return new PaymentDetailDTO(
            payment.getId(),
            payment.getStripeSessionId(),
            payment.getStripePaymentIntentId(),
            payment.getAmount(),
            payment.getCurrency(),
            payment.getStatus(),
            payment.getCreatedDate(),
            payment.getPaidDate(),
            userInfo
        );
    }
}