package com._projects.registration.service.core;

import com._projects.registration.dto.core.StatDetailDTO;
import com._projects.registration.model.core.Stat;
import com._projects.registration.model.core.Application;
import com._projects.registration.model.core.Payment;
import com._projects.registration.repository.core.StatRepository;
import com._projects.registration.repository.core.PaymentRepository;
import com._projects.registration.exceptions.ApiException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class StatDetailServiceImpl implements StatDetailService {
    private final StatRepository statRepo;
    private final PaymentRepository paymentRepo;

    @Override
    public StatDetailDTO getStatDetailBySessionId(Long sessionId) {
        Stat stat = statRepo.findBySessionId(sessionId)
                .orElseThrow(() -> new ApiException("Statistics not found for session", HttpStatus.NOT_FOUND, null));

        return convertToDetailDTO(stat);
    }

    @Override
    public StatDetailDTO convertToDetailDTO(Stat stat) {
        StatDetailDTO detailDTO = new StatDetailDTO();
        detailDTO.setId(stat.getId());
        detailDTO.setSessionId(stat.getSessionId());
        detailDTO.setReceivedAmount(stat.getReceivedAmount());
        detailDTO.setApplicationCount(stat.getApplicationCount());
        detailDTO.setExpectedAmount(stat.getExpectedAmount());
        detailDTO.setRejectionRate(stat.getRejectionRate());
        detailDTO.setCalculatedDate(stat.getCalculatedDate());
        if (stat.getSession() != null) {
            detailDTO.setSessionName(stat.getSession().getName());
            detailDTO.setSessionYear(stat.getSession().getYear());
            detailDTO.setRegistrationFee(stat.getSession().getRegistrationFee());
        }
        int completedPayments = 0;
        int pendingPayments = 0;
        int cancelledPayments = 0;
        // Compute from scratch to avoid double-counting with persisted aggregates
        BigDecimal completedAmount = BigDecimal.ZERO;
        BigDecimal pendingAmount = BigDecimal.ZERO;
        BigDecimal cancelledAmount = BigDecimal.ZERO;
        int submittedApps = 0;
        int approvedApps = 0;
        int rejectedApps = 0;
        int inProgressApps = 0;
        int totalCountForSession = 0;
        List<StatDetailDTO.ApplicationPaymentDTO> applicationDTOs = new ArrayList<>();

        if (stat.getApplications() != null) {
            // Determine session registration fee (fallback to 0 if unavailable)
            final BigDecimal sessionFee = (stat.getSession() != null && stat.getSession().getRegistrationFee() != null)
                    ? stat.getSession().getRegistrationFee()
                    : BigDecimal.ZERO;
            for (Application app : stat.getApplications()) {
                if (app.getApplicationStatus() != null) {
                    switch (app.getApplicationStatus()) {
                        case SUBMITTED:
                            submittedApps++;
                            totalCountForSession++;
                            break;
                        case APPROVED:
                            approvedApps++;
                            totalCountForSession++;
                            break;
                        case REJECTED:
                            rejectedApps++;
                            totalCountForSession++;
                            break;
                        case IN_PROGRESS:
                            inProgressApps++;
                            totalCountForSession++;
                            break;
                        case PAID:
                            // Count paid applications as part of completed payments if no explicit Payment record
                            // The Payment section below may also account for payments; we handle the no-payment-record case later
                            totalCountForSession++;
                            break;
                    }
                }

                StatDetailDTO.ApplicationPaymentDTO appDTO = new StatDetailDTO.ApplicationPaymentDTO();
                appDTO.setApplicationId(app.getId());

                if (app.getUser() != null) {
                    appDTO.setUserId(app.getUser().getId());
                    appDTO.setUserFirstName(app.getUser().getFirstName());
                    appDTO.setUserLastName(app.getUser().getLastName());
                    appDTO.setUserEmail(app.getUser().getEmail());
                }

                appDTO.setApplicationStatus(app.getApplicationStatus() != null ?
                        app.getApplicationStatus().name() : "UNKNOWN");
                appDTO.setSubmissionDate(app.getSubmissionDate());
                Payment payment = null;
                if (app.getPayments() != null && !app.getPayments().isEmpty()) {
                    payment = app.getPayments().get(0);
                }

                if (payment != null) {
                    // Use PaymentStatus enum
                    appDTO.setPaymentStatus(payment.getStatus() != null ? payment.getStatus().name().toLowerCase() : "pending");
                    appDTO.setPaymentAmount(payment.getAmount() != null ?
                            BigDecimal.valueOf(payment.getAmount()) : BigDecimal.ZERO);
                    appDTO.setPaymentDate(payment.getPaidDate());
                    // Count payments using PaymentStatus enum
                    if (com._projects.registration.model.core.enums.PaymentStatus.COMPLETED.equals(payment.getStatus())) {
                        completedPayments++;
                        if (payment.getAmount() != null) {
                            completedAmount = completedAmount.add(BigDecimal.valueOf(payment.getAmount()));
                        }
                    } else if (com._projects.registration.model.core.enums.PaymentStatus.CANCELLED.equals(payment.getStatus())) {
                        cancelledPayments++;
                        if (payment.getAmount() != null) {
                            cancelledAmount = cancelledAmount.add(BigDecimal.valueOf(payment.getAmount()));
                        }
                    } else if (com._projects.registration.model.core.enums.PaymentStatus.PENDING.equals(payment.getStatus())) {
                        pendingPayments++;
                        if (payment.getAmount() != null) {
                            pendingAmount = pendingAmount.add(BigDecimal.valueOf(payment.getAmount()));
                        }
                    }
                } else {
                    // No payment entity. If the application is already marked PAID, count it with session fee
                    if (app.getApplicationStatus() == com._projects.registration.model.core.enums.ApplicationStatus.PAID) {
                        appDTO.setPaymentStatus("completed");
                        appDTO.setPaymentAmount(sessionFee);
                        completedPayments++;
                        completedAmount = completedAmount.add(sessionFee);
                    } else {
                        appDTO.setPaymentStatus("NOT_PAID");
                        appDTO.setPaymentAmount(BigDecimal.ZERO);
                    }
                }

                applicationDTOs.add(appDTO);
            }
        }
        // Ensure receivedAmount reflects totals (pre-calculated + inferred increments)
        detailDTO.setReceivedAmount(completedAmount);
        detailDTO.setCompletedPaymentsCount(completedPayments);
        detailDTO.setPendingPaymentsCount(pendingPayments);
        detailDTO.setCancelledPaymentsCount(cancelledPayments);
        detailDTO.setCompletedPaymentsAmount(completedAmount);
        detailDTO.setPendingPaymentsAmount(pendingAmount);
        detailDTO.setCancelledPaymentsAmount(cancelledAmount);
        // Override applicationCount with fresh count from applications linked to the session
        detailDTO.setApplicationCount(totalCountForSession);
        detailDTO.setSubmittedApplicationsCount(submittedApps);
        detailDTO.setApprovedApplicationsCount(approvedApps);
        detailDTO.setRejectedApplicationsCount(rejectedApps);
        detailDTO.setInProgressApplicationsCount(inProgressApps);
        detailDTO.setApplications(applicationDTOs);

        return detailDTO;
    }
}