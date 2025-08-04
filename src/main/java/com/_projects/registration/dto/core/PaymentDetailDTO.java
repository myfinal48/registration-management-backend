package com._projects.registration.dto.core;

import lombok.Data;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;
import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class PaymentDetailDTO extends PaymentDTO {
    private Map<String, Object> userInfo;
    
    public PaymentDetailDTO(Long id, String stripeSessionId, String stripePaymentIntentId, 
                          Long amount, String currency, String status, 
                          LocalDateTime createdDate, LocalDateTime paidDate,
                          Map<String, Object> userInfo) {
        super(id, stripeSessionId, stripePaymentIntentId, amount, currency, status, createdDate, paidDate);
        this.userInfo = userInfo;
    }
}