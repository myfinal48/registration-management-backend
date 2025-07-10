package com._projects.registration.dto.core;

import lombok.Data;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class PaymentDTO {
    private Long id;
    private String stripeSessionId;
    private String stripePaymentIntentId;
    private Long amount;
    private String currency;
    private String status;
    private LocalDateTime createdDate;
    private LocalDateTime paidDate;
}