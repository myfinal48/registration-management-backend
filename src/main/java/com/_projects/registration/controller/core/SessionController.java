package com._projects.registration.controller.core;

import com._projects.registration.dto.core.SessionDTO;
import com._projects.registration.model.core.Session;
import com._projects.registration.service.core.SessionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("${api.prefix}/sessions")
public class SessionController {

    @Autowired
    private SessionService sessionService;

    @PostMapping
    public Session createSession(@RequestBody SessionDTO dto) {
        return sessionService.createSession(dto);
    }

    @GetMapping
    public List<Session> getAllSessions() {
        return sessionService.getAllSessions();
    }

    @GetMapping("/{id}")
    public Session getSessionById(@PathVariable Long id) {
        return sessionService.getSessionById(id);
    }

    @PutMapping("/{id}")
    public Session updateSession(@PathVariable Long id, @RequestBody SessionDTO dto) {
        return sessionService.updateSession(id, dto);
    }

    @DeleteMapping("/{id}")
    public void deleteSession(@PathVariable Long id) {
        sessionService.deleteSession(id);
    }

    @GetMapping("/active")
    public ResponseEntity<?> getActiveSessionsToday() {
        List<Session> sessions = sessionService.getActiveSessionsToday();
        if (!sessions.isEmpty()) {
            return ResponseEntity.ok(sessions);
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("message", "No registration session is currently open. Please check back later."));
        }
    }

    @GetMapping("/year/{year}")
    public List<Session> getSessionsByYear(@PathVariable String year) {
        return sessionService.getSessionsByYear(year);
    }
}