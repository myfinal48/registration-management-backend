package com._projects.registration.service.core;

import com._projects.registration.model.core.Payment;
import com._projects.registration.dto.core.PaymentDTO;
import com._projects.registration.dto.core.PaymentDetailDTO;
import java.util.List;

public interface PaymentService {
    String createPaymentSession(Long userId);
    String createPaymentSessionWithAmount(Long userId, Long customAmount);
    void handlePaymentSuccess(String sessionId);
    boolean isPaymentCompleted(Long userId);
    PaymentDTO getPaymentByUserId(Long userId);
    void deletePaymentByUserId(Long userId);
    Long getSessionRegistrationFee(Long userId);
    List<PaymentDTO> getAllPaymentsByUserId(Long userId);
    PaymentDTO getPaymentById(Long paymentId);
    PaymentDetailDTO getPaymentDetailById(Long paymentId);
}