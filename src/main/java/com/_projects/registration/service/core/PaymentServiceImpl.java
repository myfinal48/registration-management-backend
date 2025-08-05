package com._projects.registration.service.core;

import com._projects.registration.dto.core.PaymentDetailDTO;
import com._projects.registration.model.core.Application;
import com._projects.registration.model.core.Payment;
import com._projects.registration.model.core.enums.PaymentStatus;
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

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import com._projects.registration.model.security.User;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentServiceImpl implements PaymentService {

    private static final String ERROR_PAYMENT_NOT_FOUND = "Payment not found";
    private static final String ERROR_APPLICATION_NOT_FOUND = "Application not found";
    private static final String ERROR_PAYMENT_ALREADY_COMPLETED = "Payment already completed";
    private static final String ERROR_NO_PAYMENT_FOR_USER = "No payment found for user";
    private static final String ERROR_PAYMENT_SESSION_CREATION_FAILED = "Payment session creation failed";

    private final PaymentRepository paymentRepo;
    private final ApplicationRepository applicationRepo;
    private final AuditLogService auditLogService;
    private final EmailService emailService;
    private final SessionService sessionService;

    @Value("${stripe.api.key}")
    private String stripeApiKey;

    @Value("${stripe.payment.currency}")
    private String currency;

    @Value("${stripe.success.url}")
    private String successUrl;

    @Value("${stripe.cancel.url}")
    private String cancelUrl;

    @Override
    public String createPaymentSession(Long userId) {
        return createPaymentSession(userId, null);
    }

    @Override
    public String createPaymentSessionWithAmount(Long userId, Long customAmount) {
        return createPaymentSession(userId, customAmount);
    }

    @Override
    public String createPaymentSessionWithAmount(Long userId, Long customAmount, Long sessionId) {
        // TODO: Implement logic that uses the sessionId
        return createPaymentSession(userId, customAmount);
    }

    public String createPaymentSession(Long userId, Long customAmount) {
        Stripe.apiKey = stripeApiKey;

        List<Application> apps = applicationRepo.findAllByUserId(userId);
        if (apps.isEmpty()) {
            throw new ApiException(ERROR_APPLICATION_NOT_FOUND, HttpStatus.NOT_FOUND, null);
        }
        Application app = apps.get(0);

        // Get active session to retrieve registration fee
        List<com._projects.registration.model.core.Session> activeSessions = sessionService.getActiveSessionsToday();
        if (activeSessions.isEmpty()) {
            throw new ApiException("No active session found", HttpStatus.NOT_FOUND, null);
        }
        com._projects.registration.model.core.Session activeSession = activeSessions.get(0);

        // Check if payment already exists and handle pending payments
        Payment existingPayment = paymentRepo.findByApplicationUserId(userId).orElse(null);
        if (existingPayment != null && PaymentStatus.COMPLETED.equals(existingPayment.getStatus())) {
            throw new ApiException(ERROR_PAYMENT_ALREADY_COMPLETED, HttpStatus.CONFLICT, null);
        }
        if (existingPayment != null && PaymentStatus.PENDING.equals(existingPayment.getStatus())) {
            // Annuler l'ancien paiement en cours plutôt que le supprimer pour éviter les violations d'intégrité
            existingPayment.setStatus(PaymentStatus.CANCELLED);
            existingPayment.setCancelledDate(LocalDateTime.now());
            paymentRepo.save(existingPayment);
            log.info("Cancelled pending payment for user: {}", userId);
        }

        // Use custom amount if provided, otherwise use session registration fee (already in cents)
        Long finalAmount = customAmount != null ? customAmount : activeSession.getRegistrationFee().longValue();

        try {
            SessionCreateParams params = SessionCreateParams.builder()
                    .setMode(SessionCreateParams.Mode.PAYMENT)
                    .setSuccessUrl(successUrl)
                    .setCancelUrl(cancelUrl)
                    .addLineItem(SessionCreateParams.LineItem.builder()
                            .setQuantity(1L)
                            .setPriceData(SessionCreateParams.LineItem.PriceData.builder()
                                    .setCurrency(currency)
                                    .setUnitAmount(finalAmount)
                                    .setProductData(SessionCreateParams.LineItem.PriceData.ProductData.builder()
                                            .setName("Registration Fee - " + activeSession.getName())
                                            .build())
                                    .build())
                            .build())
                    .build();

            com.stripe.model.checkout.Session session = com.stripe.model.checkout.Session.create(params);

            Payment payment = new Payment();
            payment.setApplication(app);
            payment.setSession(activeSession);
            payment.setStripeSessionId(session.getId());
            payment.setAmount(finalAmount);
            payment.setCurrency(currency);
            payment.setStatus(PaymentStatus.PENDING); // pending par défaut (en cours)
            paymentRepo.save(payment);

            return session.getUrl();
        } catch (Exception e) {
            throw new ApiException(ERROR_PAYMENT_SESSION_CREATION_FAILED, HttpStatus.INTERNAL_SERVER_ERROR, e.getMessage());
        }
    }

    @Override
    public void handlePaymentSuccess(String sessionId) {
        Payment payment = paymentRepo.findByStripeSessionId(sessionId)
                .orElseThrow(() -> new ApiException(ERROR_PAYMENT_NOT_FOUND, HttpStatus.NOT_FOUND, null));

        payment.setStatus(PaymentStatus.COMPLETED); // completed quand succès
        payment.setPaidDate(LocalDateTime.now());
        paymentRepo.save(payment);

        log.info("Payment completed for session: {}", sessionId);

        // Audit log
        try {
            Application app = payment.getApplication();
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
            log.error("Erreur lors du logging d'audit (paiement): {}", e.getMessage());
        }

        // Envoi d'un email de confirmation à l'étudiant (candidat)
        Application app = payment.getApplication();
        if (app != null && app.getUser() != null && app.getUser().getEmail() != null) {
            String subject = "Confirmation de paiement pour " + app.getUser().getFirstName() + " " + app.getUser().getLastName();
            BigDecimal amountInUnits = BigDecimal.valueOf(payment.getAmount()).divide(BigDecimal.valueOf(100));
            String body = String.format(
                "Bonjour %s %s,\n\nVotre paiement de %.2f %s a été reçu avec succès.\n\nStatut de candidature: %s",
                app.getUser().getFirstName(),
                app.getUser().getLastName(),
                amountInUnits,
                payment.getCurrency().toUpperCase(),
                app.getApplicationStatus()
            );

            try {
                emailService.sendEmail(app.getUser().getEmail(), subject, body);
            } catch (Exception e) {
                log.error("Erreur lors de l'envoi de l'email de confirmation au candidat ({}): {}", app.getUser().getEmail(), e.getMessage());
            }
        }
    }

    @Override
    public boolean isPaymentCompleted(Long userId) {
        return paymentRepo.findByApplicationUserId(userId)
                .map(payment -> PaymentStatus.COMPLETED.equals(payment.getStatus()))
                .orElse(false);
    }

    @Override
    public boolean isPaymentCompletedForSession(Long userId, Long sessionId) {
        Optional<Payment> paymentOpt = paymentRepo.findCompletedPaymentByUserIdAndSessionId(userId, sessionId);
        return paymentOpt.isPresent();
    }

    @Override
    public Long getSessionRegistrationFee(Long userId) {
        List<com._projects.registration.model.core.Session> activeSessions = sessionService.getActiveSessionsToday();
        if (activeSessions.isEmpty()) {
            throw new ApiException("No active session found", HttpStatus.NOT_FOUND, null);
        }
        com._projects.registration.model.core.Session activeSession = activeSessions.get(0);
        return activeSession.getRegistrationFee().longValue();
    }

    @Override
    public List<PaymentDTO> getAllPaymentsByUserId(Long userId) {
        List<Payment> payments = paymentRepo.findAllPaymentsByUserId(userId);
        return payments.stream()
                .map(payment -> new PaymentDTO(
                        payment.getId(),
                        payment.getStripeSessionId(),
                        payment.getStripePaymentIntentId(),
                        payment.getAmount(),
                        payment.getCurrency(),
                        payment.getStatus() != null ? payment.getStatus().name().toLowerCase() : "pending",
                        payment.getCreatedDate(),
                        payment.getPaidDate()
                ))
                .toList();
    }

    @Override
    public PaymentDTO getPaymentById(Long paymentId) {
        return paymentRepo.findById(paymentId)
                .map(payment -> new PaymentDTO(
                        payment.getId(),
                        payment.getStripeSessionId(),
                        payment.getStripePaymentIntentId(),
                        payment.getAmount(),
                        payment.getCurrency(),
                        payment.getStatus() != null ? payment.getStatus().name().toLowerCase() : "pending",
                        payment.getCreatedDate(),
                        payment.getPaidDate()))
                .orElseThrow(() -> new ApiException(ERROR_PAYMENT_NOT_FOUND, HttpStatus.NOT_FOUND, null));
    }

    @Override
    public PaymentDTO getPaymentByUserId(Long userId) {
        Payment payment = paymentRepo.findByApplicationUserId(userId)
                .orElseThrow(() -> new ApiException(ERROR_NO_PAYMENT_FOR_USER, HttpStatus.NOT_FOUND, null));

        return new PaymentDTO(
                payment.getId(),
                payment.getStripeSessionId(),
                payment.getStripePaymentIntentId(),
                payment.getAmount(),
                payment.getCurrency(),
                payment.getStatus() != null ? payment.getStatus().name().toLowerCase() : "pending",
                payment.getCreatedDate(),
                payment.getPaidDate()
        );
    }

    @Override
    public PaymentDetailDTO getPaymentDetailById(Long paymentId) {
        Payment payment = paymentRepo.findById(paymentId)
                .orElseThrow(() -> new ApiException(ERROR_PAYMENT_NOT_FOUND, HttpStatus.NOT_FOUND, null));

        Map<String, Object> userInfo = new HashMap<>();
        Application application = payment.getApplication();
        if (application != null && application.getUser() != null) {
            User user = application.getUser();
            userInfo.put("userId", user.getId());
            userInfo.put("firstName", user.getFirstName());
            userInfo.put("lastName", user.getLastName());
            userInfo.put("email", user.getEmail());
        }

        return new PaymentDetailDTO(
                payment.getId(),
                payment.getStripeSessionId(),
                payment.getStripePaymentIntentId(),
                payment.getAmount(),
                payment.getCurrency(),
                payment.getStatus() != null ? payment.getStatus().name().toLowerCase() : "pending",
                payment.getCreatedDate(),
                payment.getPaidDate(),
                userInfo
        );
    }
}