package com._projects.registration.controller.core;

import com._projects.registration.dto.core.SessionDTO;
import com._projects.registration.model.core.Session;
import com._projects.registration.service.core.SessionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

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

    @PatchMapping("/{id}/activate")
    public Session activateSession(@PathVariable Long id) {
        return sessionService.activateSession(id);
    }

    @PutMapping("/{id}")
    public Session updateSession(@PathVariable Long id, @RequestBody SessionDTO dto) {
        return sessionService.updateSession(id, dto);
    }

    @DeleteMapping("/{id}")
    public void deleteSession(@PathVariable Long id) {
        sessionService.deleteSession(id);
    }
}