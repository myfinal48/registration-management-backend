package com._projects.registration.service.core;

import com._projects.registration.dto.core.SessionDTO;
import com._projects.registration.exceptions.BadRequestException;
import com._projects.registration.exceptions.ResourceNotFoundException;
import com._projects.registration.model.core.Session;
import com._projects.registration.repository.core.SessionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SessionServiceImpl implements SessionService {

    @Autowired
    private SessionRepository sessionRepository;

    private Session toEntity(SessionDTO dto) {
        return new Session(null, dto.getName(), dto.getYear(), false);
    }

    @Override
    public Session createSession(SessionDTO dto) {
        if (sessionRepository.existsByName(dto.getName())) {
            throw new BadRequestException("A session with this name already exists");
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
    public Session activateSession(Long id) {
        Session toActivate = sessionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Session not found"));

        List<Session> all = sessionRepository.findAll();
        for (Session session : all) {
            if (session.isActive()) {
                session.setActive(false);
                sessionRepository.save(session);
            }
        }
        toActivate.setActive(true);
        return sessionRepository.save(toActivate);
    }

    @Override
    public Session updateSession(Long id, SessionDTO dto) {
        Session session = sessionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Session not found"));
        if (sessionRepository.findAll().stream().anyMatch(s -> !s.getId().equals(id) && s.getName().equalsIgnoreCase(dto.getName()))) {
            throw new BadRequestException("A session with this name already exists");
        }
        session.setName(dto.getName());
        session.setYear(dto.getYear());
        return sessionRepository.save(session);
    }

    @Override
    public void deleteSession(Long id) {
        if (!sessionRepository.existsById(id)) {
            throw new ResourceNotFoundException("Session not found");
        }
        sessionRepository.deleteById(id);
    }
}