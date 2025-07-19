package com._projects.registration.dto.export;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SessionSummaryExportDTO {
    private String sessionName;
    private String sessionYear;
    private Long totalApplications;
    private BigDecimal expectedAmount;
    private BigDecimal receivedAmount;
    private Double rejectionRate;
    private LocalDateTime exportDate;
    private Long approvedApplications;
    private Long rejectedApplications;
    private Long pendingApplications;
}