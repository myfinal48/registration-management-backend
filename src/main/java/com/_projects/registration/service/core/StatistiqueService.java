package com._projects.registration.service.core;

import com._projects.registration.model.core.Stat;
import java.math.BigDecimal;

public interface StatistiqueService {
    Stat calculateStat(Long sessionId);
    BigDecimal calculateTotalAmount(Long sessionId);
    BigDecimal calculateExpectedAmount(Long sessionId);
    BigDecimal calculateRejectionRate(Long sessionId);
    Stat getStatBySessionId(Long sessionId);
    void fixApplicationsWithoutSession();
}