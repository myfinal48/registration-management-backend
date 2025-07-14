package com._projects.registration.service.core;

import com._projects.registration.dto.core.SessionDTO;
import com._projects.registration.exceptions.BadRequestException;
import com._projects.registration.exceptions.ResourceNotFoundException;
import com._projects.registration.model.core.Session;
import com._projects.registration.repository.core.SessionRepository;
import com._projects.registration.service.audit.AuditLogService;
import com._projects.registration.dto.audit.AuditLogRequestDTO;
import com._projects.registration.model.audit.ActionType;
import com._projects.registration.model.security.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
public class SessionServiceImpl implements SessionService {

    @Autowired
    private SessionRepository sessionRepository;
    @Autowired
    private AuditLogService auditLogService;

    private Session toEntity(SessionDTO dto) {
        return new Session(null, dto.getName(), dto.getYear(), dto.getStartDate(), dto.getEndDate(), dto.getRegistrationFee());
    }

    @Override
    public Session createSession(SessionDTO dto) {
        if (sessionRepository.existsByName(dto.getName())) {
            throw new BadRequestException("A session with this name already exists");
        }
        if (dto.getStartDate() != null && dto.getEndDate() != null && !dto.getStartDate().isBefore(dto.getEndDate())) {
            throw new BadRequestException("Start date must be before end date");
        }
        if (sessionRepository.existsOverlappingSession(dto.getStartDate(), dto.getEndDate(), null)) {
            throw new BadRequestException("There is already an active session during this period.");
        }
        if (dto.getRegistrationFee() == null) {
            dto.setRegistrationFee(0.0);
        }
        Session session = toEntity(dto);
        Session savedSession = sessionRepository.save(session);
        // Audit log
        try {
            AuditLogRequestDTO logDto = new AuditLogRequestDTO();
            // Pas d'utilisateur authentifié ici, donc userId/userRole null
            logDto.setUserId(null);
            logDto.setUserRole(null);
            logDto.setActionType(ActionType.SESSION_CREATION);
            logDto.setTarget("Session");
            logDto.setTargetId(savedSession.getId());
            logDto.setSuccess(true);
            logDto.setDetails("Session created: " + savedSession.getName());
            auditLogService.log(logDto);
        } catch (Exception e) {
            System.err.println("Erreur lors du logging d'audit (création session): " + e.getMessage());
        }
        return savedSession;
    }

    @Override
    public Session createSession(SessionDTO dto, User user) {
        if (sessionRepository.existsByName(dto.getName())) {
            throw new BadRequestException("A session with this name already exists");
        }
        if (dto.getStartDate() != null && dto.getEndDate() != null && !dto.getStartDate().isBefore(dto.getEndDate())) {
            throw new BadRequestException("Start date must be before end date");
        }
        Session session = toEntity(dto);
        Session savedSession = sessionRepository.save(session);
        // Audit log
        try {
            AuditLogRequestDTO logDto = new AuditLogRequestDTO();
            logDto.setUserId(user != null ? user.getId() : null);
            logDto.setUserRole(user != null ? user.getRole().name() : null);
            logDto.setActionType(ActionType.SESSION_CREATION);
            logDto.setTarget("Session");
            logDto.setTargetId(savedSession.getId());
            logDto.setSuccess(true);
            logDto.setDetails("Session created: " + savedSession.getName());
            auditLogService.log(logDto);
        } catch (Exception e) {
            System.err.println("Erreur lors du logging d'audit (création session): " + e.getMessage());
        }
        return savedSession;
    }

    @Override
    public List<Session> getAllSessions() {
        return sessionRepository.findAll();
    }

    @Override
    public Session getSessionById(Long id) {
        return sessionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Session not found"));
    }

    @Override
    public Session updateSession(Long id, SessionDTO dto) {
        Session session = sessionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Session not found"));
        if (sessionRepository.existsByNameAndIdNot(dto.getName(), id)) {
            throw new BadRequestException("A session with this name already exists");
        }
        if (dto.getStartDate() != null && dto.getEndDate() != null && !dto.getStartDate().isBefore(dto.getEndDate())) {
            throw new BadRequestException("Start date must be before end date");
        }
        if (sessionRepository.existsOverlappingSession(dto.getStartDate(), dto.getEndDate(), id)) {
            throw new BadRequestException("There is already an active session during this period.");
        }
        if (dto.getRegistrationFee() == null) {
            dto.setRegistrationFee(0.0);
        }
        session.setName(dto.getName());
        session.setYear(dto.getYear());
        session.setStartDate(dto.getStartDate());
        session.setEndDate(dto.getEndDate());
        session.setRegistrationFee(dto.getRegistrationFee());
        return sessionRepository.save(session);
    }

    @Override
    public void deleteSession(Long id) {
        if (!sessionRepository.existsById(id)) {
            throw new ResourceNotFoundException("Session not found");
        }
        sessionRepository.deleteById(id);
    }

    @Override
    public List<Session> getActiveSessionsToday() {
        LocalDate today = LocalDate.now();
        return sessionRepository.findByStartDateLessThanEqualAndEndDateGreaterThanEqual(today, today);
    }

    @Override
    public List<Session> getSessionsByYear(String year) {
        return sessionRepository.findByYear(year);
    }
}