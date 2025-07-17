package com._projects.registration.service.core;

import com._projects.registration.dto.core.StatDetailDTO;
import com._projects.registration.model.core.Stat;
import com._projects.registration.model.core.CandidateApplication;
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
import java.util.Map;
import java.util.stream.Collectors;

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
        
        // Basic stat information
        detailDTO.setId(stat.getId());
        detailDTO.setSessionId(stat.getSessionId());
        detailDTO.setReceivedAmount(stat.getReceivedAmount());
        detailDTO.setApplicationCount(stat.getApplicationCount());
        detailDTO.setExpectedAmount(stat.getExpectedAmount());
        detailDTO.setRejectionRate(stat.getRejectionRate());
        detailDTO.setCalculatedDate(stat.getCalculatedDate());
        
        // Session information
        if (stat.getSession() != null) {
            detailDTO.setSessionName(stat.getSession().getName());
            detailDTO.setSessionYear(stat.getSession().getYear());
            detailDTO.setRegistrationFee(stat.getSession().getRegistrationFee());
        }
        
        // Payment summary
        int completedPayments = 0;
        int pendingPayments = 0;
        BigDecimal completedAmount = BigDecimal.ZERO;
        BigDecimal pendingAmount = BigDecimal.ZERO;
        
        // Application status summary
        int submittedApps = 0;
        int approvedApps = 0;
        int rejectedApps = 0;
        int inProgressApps = 0;
        
        // Applications with payment details
        List<StatDetailDTO.ApplicationPaymentDTO> applicationDTOs = new ArrayList<>();
        
        if (stat.getApplications() != null) {
            for (CandidateApplication app : stat.getApplications()) {
                // Count by status
                if (app.getApplicationStatus() != null) {
                    switch (app.getApplicationStatus()) {
                        case SUBMITTED:
                            submittedApps++;
                            break;
                        case APPROVED:
                            approvedApps++;
                            break;
                        case REJECTED:
                            rejectedApps++;
                            break;
                        case IN_PROGRESS:
                            inProgressApps++;
                            break;
                    }
                }
                
                // Create application DTO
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
                
                // Find payment for this application
                Payment payment = null;
                if (app.getPayments() != null && !app.getPayments().isEmpty()) {
                    payment = app.getPayments().get(0);
                }
                
                if (payment != null) {
                    appDTO.setPaymentStatus(payment.getStatus());
                    appDTO.setPaymentAmount(payment.getAmount() != null ? 
                        BigDecimal.valueOf(payment.getAmount()) : BigDecimal.ZERO);
                    appDTO.setPaymentDate(payment.getPaidDate());
                    
                    // Count payments
                    if ("completed".equalsIgnoreCase(payment.getStatus())) {
                        completedPayments++;
                        if (payment.getAmount() != null) {
                            completedAmount = completedAmount.add(BigDecimal.valueOf(payment.getAmount()));
                        }
                    } else if ("pending".equalsIgnoreCase(payment.getStatus())) {
                        pendingPayments++;
                        if (payment.getAmount() != null) {
                            pendingAmount = pendingAmount.add(BigDecimal.valueOf(payment.getAmount()));
                        }
                    }
                } else {
                    appDTO.setPaymentStatus("NOT_PAID");
                    appDTO.setPaymentAmount(BigDecimal.ZERO);
                }
                
                applicationDTOs.add(appDTO);
            }
        }
        
        // Set payment summary
        detailDTO.setCompletedPaymentsCount(completedPayments);
        detailDTO.setPendingPaymentsCount(pendingPayments);
        detailDTO.setCompletedPaymentsAmount(completedAmount);
        detailDTO.setPendingPaymentsAmount(pendingAmount);
        
        // Set application status summary
        detailDTO.setSubmittedApplicationsCount(submittedApps);
        detailDTO.setApprovedApplicationsCount(approvedApps);
        detailDTO.setRejectedApplicationsCount(rejectedApps);
        detailDTO.setInProgressApplicationsCount(inProgressApps);
        
        // Set applications
        detailDTO.setApplications(applicationDTOs);
        
        return detailDTO;
    }
}