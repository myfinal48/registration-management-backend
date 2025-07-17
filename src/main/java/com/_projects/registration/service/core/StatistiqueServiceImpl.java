package com._projects.registration.service.core;

import com._projects.registration.model.core.Stat;
import com._projects.registration.model.core.Session;
import com._projects.registration.model.core.CandidateApplication;
import com._projects.registration.repository.core.StatRepository;
import com._projects.registration.repository.core.SessionRepository;
import com._projects.registration.repository.core.CandidateApplicationRepository;
import com._projects.registration.exceptions.ApiException;
import com._projects.registration.service.audit.AuditLogService;
import com._projects.registration.dto.audit.AuditLogRequestDTO;
import com._projects.registration.model.audit.ActionType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class StatistiqueServiceImpl implements StatistiqueService {
    private final StatRepository statRepo;
    private final SessionRepository sessionRepo;
    private final CandidateApplicationRepository applicationRepo;
    private final AuditLogService auditLogService;

    @Override
    @Transactional
    public Stat calculateStat(Long sessionId) {
        // Validate session exists
        Session session = sessionRepo.findById(sessionId)
            .orElseThrow(() -> new ApiException("Session not found", HttpStatus.NOT_FOUND, null));
        
        // Calculate all statistics
        BigDecimal totalAmount = calculateTotalAmount(sessionId);
        BigDecimal expectedAmount = calculateExpectedAmount(sessionId);
        BigDecimal rejectionRate = calculateRejectionRate(sessionId);
        Long applicationCount = statRepo.countSubmittedApplications(sessionId);
        
        // Create or update stat
        Stat stat = statRepo.findBySessionId(sessionId)
            .orElse(new Stat());
        
        stat.setSessionId(sessionId);
        stat.setReceivedAmount(totalAmount);
        stat.setApplicationCount(applicationCount.intValue());
        stat.setExpectedAmount(expectedAmount);
        stat.setRejectionRate(rejectionRate);
        stat.setCalculatedDate(LocalDateTime.now());
        
        Stat savedStat = statRepo.save(stat);
        
        // Audit log
        try {
            AuditLogRequestDTO logDto = new AuditLogRequestDTO();
            logDto.setActionType(ActionType.EXPORT_DOWNLOAD);
            logDto.setTarget("Statistics");
            logDto.setTargetId(savedStat.getId());
            logDto.setSuccess(true);
            logDto.setDetails("Statistics calculated for session: " + sessionId);
            auditLogService.log(logDto);
        } catch (Exception e) {
            log.error("Error logging statistics calculation", e);
        }
        
        return savedStat;
    }

    @Override
    public BigDecimal calculateTotalAmount(Long sessionId) {
        BigDecimal total = statRepo.calculateTotalReceivedAmount(sessionId);
        //log.info(">>> calculateTotalAmount for session {}: {}", sessionId, total);
        return total != null ? total : BigDecimal.ZERO;
    }

    @Override
    public BigDecimal calculateExpectedAmount(Long sessionId) {
        Session session = sessionRepo.findById(sessionId)
            .orElseThrow(() -> new ApiException("Session not found", HttpStatus.NOT_FOUND, null));
        
        Long applicationCount = statRepo.countSubmittedApplications(sessionId);
        BigDecimal registrationFee = session.getRegistrationFee();
        
        // log.info(">>> calculateExpectedAmount for session {}: {} applications × {} = {}", 
        //         sessionId, applicationCount, registrationFee, registrationFee.multiply(BigDecimal.valueOf(applicationCount)));
        
        return registrationFee.multiply(BigDecimal.valueOf(applicationCount));
    }

    @Override
    public BigDecimal calculateRejectionRate(Long sessionId) {
        Long totalSubmitted = statRepo.countSubmittedApplications(sessionId);
        Long totalRejected = statRepo.countRejectedApplications(sessionId);
        
        if (totalSubmitted == 0) {
            return BigDecimal.ZERO;
        }
        
        return BigDecimal.valueOf(totalRejected)
            .divide(BigDecimal.valueOf(totalSubmitted), 4, RoundingMode.HALF_UP);
    }

    @Override
    public Stat getStatBySessionId(Long sessionId) {
        return statRepo.findBySessionId(sessionId)
            .orElseThrow(() -> new ApiException("Statistics not found for session", HttpStatus.NOT_FOUND, null));
    }

    @Override
    @Transactional
    public void fixApplicationsWithoutSession() {
        // Find active session
        java.time.LocalDate today = java.time.LocalDate.now();
        java.util.List<Session> activeSessions = sessionRepo.findByStartDateLessThanEqualAndEndDateGreaterThanEqual(today, today);
        
        if (activeSessions.isEmpty()) {
            throw new ApiException("No active session found", HttpStatus.NOT_FOUND, null);
        }
        
        Session activeSession = activeSessions.get(0);
        
        // Find applications without session
        java.util.List<CandidateApplication> appsWithoutSession = applicationRepo.findAll().stream()
            .filter(app -> app.getSession() == null)
            .collect(java.util.stream.Collectors.toList());
        
        // Associate them with active session
        appsWithoutSession.forEach(app -> {
            app.setSession(activeSession);
            applicationRepo.save(app);
        });
        
        //log.info("Fixed {} applications without session", appsWithoutSession.size());
    }
}