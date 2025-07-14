package com._projects.registration.controller.core;

import com._projects.registration.service.core.ApplicationFinalizationService;
import com._projects.registration.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com._projects.registration.exceptions.ApiException;

@RestController
@RequestMapping("${api.prefix}/applications")
@RequiredArgsConstructor
public class ApplicationController {
    private final ApplicationFinalizationService service;
    private final UserService userService;

    @PostMapping("/submit")
    public ResponseEntity<?> submitApplication(@AuthenticationPrincipal com._projects.registration.model.security.User user) {
        Long userId = user.getId();
        try {
            service.submitApplication(userId, user);
            return ResponseEntity.ok("Application submitted successfully!");
        } catch (ApiException e) {
            if (e.getStatus() == HttpStatus.CONFLICT) {
                return ResponseEntity.status(HttpStatus.CONFLICT).body("Application already submitted.");
            } else if (e.getStatus() == HttpStatus.BAD_REQUEST) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("All steps and documents must be validated before submission.");
            } else {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
            }
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }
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
}