package com._projects.registration.repository.core;

import com._projects.registration.model.core.Stat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.math.BigDecimal;
import java.util.Optional;

@Repository
public interface StatRepository extends JpaRepository<Stat, Long> {
    Optional<Stat> findBySessionId(Long sessionId);
    
    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payment p JOIN p.application a WHERE a.session.id = :sessionId AND p.status = com._projects.registration.model.core.enums.PaymentStatus.COMPLETED")
    BigDecimal calculateTotalReceivedAmount(@Param("sessionId") Long sessionId);
    
    @Query("SELECT COUNT(a) FROM Application a WHERE a.session.id = :sessionId AND a.applicationStatus IN ('IN_PROGRESS', 'SUBMITTED', 'APPROVED', 'REJECTED', 'PAID')")
    Long countSubmittedApplications(@Param("sessionId") Long sessionId);
    
    @Query("SELECT COUNT(a) FROM Application a WHERE a.session.id = :sessionId AND a.applicationStatus = 'REJECTED'")
    Long countRejectedApplications(@Param("sessionId") Long sessionId);
}