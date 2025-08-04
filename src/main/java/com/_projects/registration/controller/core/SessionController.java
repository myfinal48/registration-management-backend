package com._projects.registration.controller.core;

import com._projects.registration.dto.core.SessionDTO;
import com._projects.registration.model.core.Session;
import com._projects.registration.model.security.User;
import com._projects.registration.service.core.SessionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

import java.util.List;

@RestController
@RequestMapping("${api.prefix}/sessions")
public class SessionController {

    @Autowired
    private SessionService sessionService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Session createSession(@Valid @RequestBody SessionDTO dto, @AuthenticationPrincipal User user) {
        return sessionService.createSession(dto, user);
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
    @PreAuthorize("hasRole('ADMIN')")
    public Session updateSession(@PathVariable Long id, @Valid @RequestBody SessionDTO dto) {
        return sessionService.updateSession(id, dto);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public void deleteSession(@PathVariable Long id) {
        sessionService.deleteSession(id);
    }

    @GetMapping("/active")
    public List<Session> getActiveSessionsToday() {
        return sessionService.getActiveSessionsToday();
    }

    @GetMapping("/year/{year}")
    public List<Session> getSessionsByYear(@PathVariable String year) {
        return sessionService.getSessionsByYear(year);
    }
}