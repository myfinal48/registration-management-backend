package com._projects.registration.dto.core;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class StatDTO {
    private Long id;
    private Long sessionId;
    private String sessionName;
    private String sessionYear;
    private BigDecimal receivedAmount;
    private Integer applicationCount;
    private BigDecimal expectedAmount;
    private BigDecimal rejectionRate;
    private LocalDateTime calculatedDate;
}