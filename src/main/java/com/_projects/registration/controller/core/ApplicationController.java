package com._projects.registration.controller.core;

import com._projects.registration.service.core.ApplicationFinalizationService;
import com._projects.registration.service.UserService;
import com._projects.registration.dto.core.CreateApplicationRequestDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com._projects.registration.exceptions.ApiException;
import jakarta.validation.Valid;

@RestController
@RequestMapping("${api.prefix}/applications")
@RequiredArgsConstructor
public class ApplicationController {
    private final ApplicationFinalizationService service;
    private final UserService userService;

    // Optional: endpoint for admin to revert to IN_PROGRESS
    @PostMapping("/revert/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> revertToInProgress(@PathVariable Long userId) {
        service.revertToInProgress(userId);
        return ResponseEntity.ok("Status reverted to IN_PROGRESS");
    }

    // Admin endpoint to reset all steps to IN_PROGRESS for a candidate
    @PostMapping("/reset-steps/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> resetAllStepsToInProgress(@PathVariable Long userId) {
        service.resetAllStepsToInProgress(userId);
        return ResponseEntity.ok("All steps reset to IN_PROGRESS");
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'AGENT')")
    public ResponseEntity<?> getAllByStatus(@RequestParam(required = false) String status) {
        if (status != null) {
            return ResponseEntity.ok(service.getAllByStatus(status));
        } else {
            return ResponseEntity.ok(service.getAll());
        }
    }

    @GetMapping("/statuses")
    public ResponseEntity<?> getStatuses() {
        return ResponseEntity.ok(java.util.Arrays.stream(com._projects.registration.model.core.enums.ApplicationStatus.values()).map(Enum::name).toList());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'AGENT')")
    public ResponseEntity<?> getById(@PathVariable Long id) {
        return ResponseEntity.ok(service.getById(id));
    }

    // GET /applications/{id} for candidate - Get candidate's own application details
    @GetMapping("/candidate/{id}")
    @PreAuthorize("hasRole('CANDIDATE')")
    public ResponseEntity<?> getMyApplicationById(
            @PathVariable Long id,
            @AuthenticationPrincipal com._projects.registration.model.security.User user) {
        var application = service.getById(id);
        if (application == null) {
            return ResponseEntity.notFound().build();
        }
        // Check if the application belongs to the authenticated user
        if (!application.getUser().getId().equals(user.getId())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Access denied");
        }
        return ResponseEntity.ok(application);
    }

    // POST /applications - Create and submit a new application for a candidate
    @PostMapping
    @PreAuthorize("hasRole('CANDIDATE')")
    public ResponseEntity<?> createAndSubmitApplication(
            @AuthenticationPrincipal com._projects.registration.model.security.User user,
            @Valid @RequestBody CreateApplicationRequestDTO request) {
        // Créer l'application avec les nouvelles informations
        var application = service.createAndSubmitApplication(
            user.getId(),
            request.getSessionId(),
            request.getMajorId(),
            request.getStepIds()
        );
        return ResponseEntity.ok(application);
    }

    // GET /applications/mine - Get candidate's own applications
    @GetMapping("/mine")
    @PreAuthorize("hasRole('CANDIDATE')")
    public ResponseEntity<?> getMyApplications(@AuthenticationPrincipal com._projects.registration.model.security.User user) {
        var applications = service.getApplicationsByCandidate(user.getId());
        return ResponseEntity.ok(applications);
    }



    // GET /applications/assigned - Get applications assigned to the agent
    @GetMapping("/assigned")
    @PreAuthorize("hasRole('AGENT')")
    public ResponseEntity<?> getAssignedApplications(@AuthenticationPrincipal com._projects.registration.model.security.User user) {
        var applications = service.getApplicationsByAgent(user.getId());
        return ResponseEntity.ok(applications);
    }

    // PATCH /applications/{id}/assign-agent - Assign agent to application (admin only)
    @PatchMapping("/{id}/assign-agent")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> assignAgentToApplication(
            @PathVariable Long id,
            @RequestParam Long agentId) {
        service.assignAgentToApplication(id, agentId);
        return ResponseEntity.ok("Agent assigned successfully");
    }

    // PATCH /applications/{id}/reassign-agent - Réattribution manuelle d'un agent (admin only)
    @PatchMapping("/{id}/reassign-agent")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> reassignAgentToApplication(
            @PathVariable Long id,
            @RequestParam Long newAgentId) {
        service.reassignAgentToApplication(id, newAgentId);
        return ResponseEntity.ok("Agent reassigned successfully");
    }
}