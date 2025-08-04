package com._projects.registration.service.core;

import com._projects.registration.model.core.Payment;
import com._projects.registration.dto.core.PaymentDTO;
import com._projects.registration.dto.core.PaymentDetailDTO;
import java.util.List;

public interface PaymentService {
    String createPaymentSession(Long userId);
    String createPaymentSessionWithAmount(Long userId, Long customAmount);
    String createPaymentSessionWithAmount(Long userId, Long customAmount, Long sessionId);
    void handlePaymentSuccess(String sessionId);
    boolean isPaymentCompleted(Long userId);
    boolean isPaymentCompletedForSession(Long userId, Long sessionId);
    PaymentDTO getPaymentByUserId(Long userId);
    // La méthode deletePaymentByUserId a été retirée car elle n'est plus nécessaire avec la gestion des paiements par session
    Long getSessionRegistrationFee(Long userId);
    List<PaymentDTO> getAllPaymentsByUserId(Long userId);
    PaymentDTO getPaymentById(Long paymentId);
    PaymentDetailDTO getPaymentDetailById(Long paymentId);
}