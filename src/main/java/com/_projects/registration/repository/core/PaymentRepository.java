package com._projects.registration.repository.core;

import com._projects.registration.model.core.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {
    Optional<Payment> findByApplicationUserId(Long userId);
    Optional<Payment> findByStripeSessionId(String sessionId);
}