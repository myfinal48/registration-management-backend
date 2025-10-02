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
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.util.Currency;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import com._projects.registration.model.security.User;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import com._projects.registration.service.audit.AuditLogService;
import com._projects.registration.dto.audit.AuditLogRequestDTO;
import com._projects.registration.model.audit.ActionType;
import com._projects.registration.service.email.EmailService;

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
    private final StatistiqueService statistiqueService;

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
        return createPaymentSession(userId, customAmount);
    }

    public String createPaymentSession(Long userId, Long customAmount) {
        Stripe.apiKey = stripeApiKey;

        List<Application> apps = applicationRepo.findAllByUserId(userId);
        if (apps.isEmpty()) {
            throw new ApiException(ERROR_APPLICATION_NOT_FOUND, HttpStatus.NOT_FOUND, null);
        }
        Application app = apps.get(0);

        com._projects.registration.model.core.Session targetSession = app.getSession();
        if (targetSession == null) {
            List<com._projects.registration.model.core.Session> activeSessions = sessionService.getActiveSessionsToday();
            if (activeSessions.isEmpty()) {
                throw new ApiException("No active session found", HttpStatus.NOT_FOUND, null);
            }
            targetSession = activeSessions.get(0);
        }

        List<Payment> existingPayments = paymentRepo.findAllPaymentsByUserId(userId);
        
        boolean hasCompletedPayment = existingPayments.stream()
                .anyMatch(p -> PaymentStatus.COMPLETED.equals(p.getStatus()));
        if (hasCompletedPayment) {
            throw new ApiException(ERROR_PAYMENT_ALREADY_COMPLETED, HttpStatus.CONFLICT, null);
        }
        
        List<Payment> paymentsToDelete = existingPayments.stream()
                .filter(p -> PaymentStatus.PENDING.equals(p.getStatus()) || PaymentStatus.CANCELLED.equals(p.getStatus()))
                .toList();
        if (!paymentsToDelete.isEmpty()) {
            paymentRepo.deleteAll(paymentsToDelete);
            log.info("Deleted {} pending/cancelled payment(s) for user: {}", paymentsToDelete.size(), userId);
        }

        Long finalAmount = customAmount != null ? customAmount : targetSession.getRegistrationFee().longValue();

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
                                            .setName("Registration Fee - " + targetSession.getName())
                                            .build())
                                    .build())
                            .build())
                    .build();

            com.stripe.model.checkout.Session session = com.stripe.model.checkout.Session.create(params);

            Payment payment = new Payment();
            payment.setApplication(app);
            payment.setSession(targetSession);
            payment.setStripeSessionId(session.getId());
            payment.setAmount(finalAmount);
            payment.setCurrency(currency);
            payment.setStatus(PaymentStatus.PENDING);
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

        payment.setStatus(PaymentStatus.COMPLETED);
        payment.setPaidDate(LocalDateTime.now());
        paymentRepo.save(payment);

        try {
            Application app = payment.getApplication();
            if (app != null) {
                app.setApplicationStatus(com._projects.registration.model.core.enums.ApplicationStatus.PAID);
                applicationRepo.save(app);
                log.info("Application {} marked as PAID after payment session {}", app.getId(), sessionId);
                try {
                    if (app.getSession() != null && app.getSession().getId() != null) {
                        statistiqueService.calculateStat(app.getSession().getId());
                        log.info("Statistics recalculated for session {} after payment {}", app.getSession().getId(), sessionId);
                    }
                } catch (Exception ex) {
                    log.warn("Failed to recalculate statistics after payment {}: {}", sessionId, ex.getMessage());
                }
            }
        } catch (Exception e) {
            log.error("Failed to update application status to PAID for session {}", sessionId, e);
        }

        log.info("Payment completed for session: {}", sessionId);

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

        Application app = payment.getApplication();
        if (app != null && app.getUser() != null && app.getUser().getEmail() != null) {
            String subject = "Confirmation de paiement pour " + app.getUser().getFirstName() + " " + app.getUser().getLastName();
            String currencyCode = payment.getCurrency() != null ? payment.getCurrency().toUpperCase() : (this.currency != null ? this.currency.toUpperCase() : "XAF");
            int fractionDigits = 2;
            try {
                fractionDigits = Currency.getInstance(currencyCode).getDefaultFractionDigits();
            } catch (Exception ex) {
                log.warn("Unknown currency '{}', defaulting to 2 fraction digits for email formatting", currencyCode);
            }

            BigDecimal rawAmount = BigDecimal.valueOf(payment.getAmount());
            BigDecimal displayAmount = fractionDigits > 0 ? rawAmount.movePointLeft(fractionDigits) : rawAmount;

            NumberFormat nf = NumberFormat.getNumberInstance(Locale.US);
            nf.setGroupingUsed(true);
            nf.setMinimumFractionDigits(Math.max(0, fractionDigits));
            nf.setMaximumFractionDigits(Math.max(0, fractionDigits));
            String amountFormatted = nf.format(displayAmount);

            String body = String.format(
                "Bonjour %s %s,\n\nVotre paiement de %s %s a été reçu avec succès.\n\nStatut de candidature: %s",
                app.getUser().getFirstName(),
                app.getUser().getLastName(),
                amountFormatted,
                currencyCode,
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
        try {
            List<Payment> payments = paymentRepo.findAllPaymentsByUserId(userId);
            return payments.stream()
                    .anyMatch(payment -> PaymentStatus.COMPLETED.equals(payment.getStatus()));
        } catch (Exception e) {
            log.error("Error checking payment completion for user {}: {}", userId, e.getMessage());
            return false;
        }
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
        try {
            List<Payment> payments = paymentRepo.findAllPaymentsByUserId(userId);
            if (payments.isEmpty()) {
                throw new ApiException(ERROR_NO_PAYMENT_FOR_USER, HttpStatus.NOT_FOUND, null);
            }
            
            Payment payment = payments.stream()
                    .max((p1, p2) -> p1.getCreatedDate().compareTo(p2.getCreatedDate()))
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
        } catch (Exception e) {
            log.error("Error getting payment for user {}: {}", userId, e.getMessage());
            throw new ApiException(ERROR_NO_PAYMENT_FOR_USER, HttpStatus.NOT_FOUND, null);
        }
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
