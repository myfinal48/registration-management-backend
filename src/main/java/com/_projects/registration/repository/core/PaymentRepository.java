package com._projects.registration.repository.core;

import com._projects.registration.model.core.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {
    Optional<Payment> findByApplicationUserId(Long userId);
    
    @Query("SELECT p FROM Payment p WHERE p.application.user.id = :userId")
    List<Payment> findAllPaymentsByUserId(@Param("userId") Long userId);
    Optional<Payment> findByStripeSessionId(String sessionId);
}