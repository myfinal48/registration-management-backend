package com._projects.registration.service.core;

import com._projects.registration.model.core.Application;
import com._projects.registration.model.core.Payment;
import com._projects.registration.repository.core.ApplicationRepository;
import com._projects.registration.repository.core.PaymentRepository;
import com._projects.registration.exceptions.ApiException;
import com._projects.registration.dto.core.PaymentDTO;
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

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentServiceImpl implements PaymentService {
    private final PaymentRepository paymentRepo;
    private final ApplicationRepository applicationRepo;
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

    @Override
    public String createPaymentSession(Long userId) {
        return createPaymentSession(userId, paymentAmount);
    }

    public String createPaymentSession(Long userId, Long customAmount) {
        Stripe.apiKey = stripeApiKey;
        
        List<Application> apps = applicationRepo.findAllByUserId(userId);
        if (apps.isEmpty()) {
            throw new ApiException("Application not found", HttpStatus.NOT_FOUND, null);
        }
        Application app = apps.get(0);
        
        // Check if payment already exists
        Payment existingPayment = paymentRepo.findByApplicationUserId(userId).orElse(null);
        if (existingPayment != null && "completed".equals(existingPayment.getStatus())) {
            throw new ApiException("Payment already completed", HttpStatus.CONFLICT, null);
        }
        if (existingPayment != null && "pending".equals(existingPayment.getStatus())) {
            throw new ApiException("Payment session already exists", HttpStatus.CONFLICT, null);
        }
        
        Long finalAmount = customAmount != null ? customAmount : paymentAmount;
        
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
            
            Session session = Session.create(params);
            
            Payment payment = new Payment();
            payment.setApplication(app);
            payment.setStripeSessionId(session.getId());
            payment.setAmount(finalAmount);
            payment.setCurrency(currency);
            payment.setStatus("pending");
            payment.setCreatedDate(LocalDateTime.now());
            paymentRepo.save(payment);
            
            return session.getUrl();
        } catch (Exception e) {
            throw new ApiException("Payment session creation failed", HttpStatus.INTERNAL_SERVER_ERROR, e.getMessage());
        }
    }

    @Override
    public void handlePaymentSuccess(String sessionId) {
        Payment payment = paymentRepo.findByStripeSessionId(sessionId)
            .orElseThrow(() -> new ApiException("Payment not found", HttpStatus.NOT_FOUND, null));
        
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
            System.err.println("Erreur lors du logging d'audit (paiement): " + e.getMessage());
        }
        // Envoi d'un email de confirmation à l'étudiant (candidat)
        Application app = payment.getApplication();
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
        return paymentRepo.findByApplicationUserId(userId)
            .map(payment -> "completed".equals(payment.getStatus()))
            .orElse(false);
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

    @Override
    public void deletePaymentByUserId(Long userId) {
        Payment payment = paymentRepo.findByApplicationUserId(userId)
            .orElseThrow(() -> new ApiException("No payment found for user", HttpStatus.NOT_FOUND, null));
        
        paymentRepo.delete(payment);
        log.info("Payment deleted for user: {}", userId);
    }
}