package com._projects.registration.dto.core;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class StatDetailDTO {
    private Long id;
    private Long sessionId;
    private String sessionName;
    private String sessionYear;
    private BigDecimal receivedAmount;
    private Integer applicationCount;
    private BigDecimal expectedAmount;
    private BigDecimal rejectionRate;
    private LocalDateTime calculatedDate;
    private BigDecimal registrationFee;
    
    // Payment summary
    private Integer completedPaymentsCount;
    private Integer pendingPaymentsCount;
    private BigDecimal completedPaymentsAmount;
    private BigDecimal pendingPaymentsAmount;
    
    // Application status summary
    private Integer submittedApplicationsCount;
    private Integer approvedApplicationsCount;
    private Integer rejectedApplicationsCount;
    private Integer inProgressApplicationsCount;
    
    // List of applications with payment status
    private List<ApplicationPaymentDTO> applications;
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ApplicationPaymentDTO {
        private Long applicationId;
        private Long userId;
        private String userFirstName;
        private String userLastName;
        private String userEmail;
        private String applicationStatus;
        private LocalDateTime submissionDate;
        private String paymentStatus;
        private BigDecimal paymentAmount;
        private LocalDateTime paymentDate;
    }
}