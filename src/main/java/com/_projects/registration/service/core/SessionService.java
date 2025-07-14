package com._projects.registration.service.core;

import com._projects.registration.dto.core.SessionDTO;
import com._projects.registration.model.core.Session;
import com._projects.registration.model.security.User;
import java.util.List;

public interface SessionService {
    Session createSession(SessionDTO dto);
    List<Session> getAllSessions();
    Session getSessionById(Long id);
    Session updateSession(Long id, SessionDTO dto);
    void deleteSession(Long id);
    List<Session> getActiveSessionsToday();
    List<Session> getSessionsByYear(String year);
    Session createSession(SessionDTO dto, User user);
}