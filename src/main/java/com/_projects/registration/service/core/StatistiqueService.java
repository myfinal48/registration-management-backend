package com._projects.registration.service.core;

import com._projects.registration.model.core.Stat;
import java.math.BigDecimal;

public interface StatistiqueService {
    Stat calculateStat(Long sessionId);
    BigDecimal calculateMontantTotal(Long sessionId);
    BigDecimal calculateMontantAttendu(Long sessionId);
    BigDecimal calculateTauxRejet(Long sessionId);
    Stat getStatBySessionId(Long sessionId);
    void fixApplicationsWithoutSession();
}