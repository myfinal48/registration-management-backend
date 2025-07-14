package com._projects.registration.service.core;

import com._projects.registration.dto.core.SessionDTO;
import com._projects.registration.exceptions.BadRequestException;
import com._projects.registration.exceptions.ResourceNotFoundException;
import com._projects.registration.model.core.Session;
import com._projects.registration.repository.core.SessionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
public class SessionServiceImpl implements SessionService {

    @Autowired
    private SessionRepository sessionRepository;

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
        return sessionRepository.save(session);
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