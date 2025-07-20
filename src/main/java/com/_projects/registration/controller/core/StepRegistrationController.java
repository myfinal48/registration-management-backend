package com._projects.registration.controller.core;

import com._projects.registration.dto.core.SubmissionStatusDTO;
import com._projects.registration.service.core.StepRegistrationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import com._projects.registration.model.security.User;
import com._projects.registration.dto.core.Step1DTO;
import com._projects.registration.dto.core.Step3DTO;
import jakarta.validation.Valid;
import com.fasterxml.jackson.databind.ObjectMapper;
import com._projects.registration.model.core.StepRegistration;
import com._projects.registration.dto.core.ApplicationSubmissionResponseDTO;

import java.util.Map;

@RestController
@RequestMapping("${api.prefix}/steps")
@RequiredArgsConstructor
@PreAuthorize("hasRole('CANDIDATE')")
public class StepRegistrationController {

    private final StepRegistrationService service;
    private final ObjectMapper objectMapper;

    @PostMapping("/1")
    public ResponseEntity<?> saveStep1(@Valid @RequestBody Step1DTO dto, @AuthenticationPrincipal User user) {
        Long agentId = user.getRole().name().equals("AGENT") ? user.getId() : null;
        StepRegistration saved = service.saveOrUpdateStep(user.getId(), 1, objectMapper.convertValue(dto, Map.class), agentId);
        return ResponseEntity.ok(saved);
    }

    @PostMapping("/3")
    public ResponseEntity<?> saveStep3(@Valid @RequestBody Step3DTO dto, @AuthenticationPrincipal User user) {
        Long agentId = user.getRole().name().equals("AGENT") ? user.getId() : null;
        StepRegistration saved = service.saveOrUpdateStep(user.getId(), 3, objectMapper.convertValue(dto, Map.class), agentId);
        return ResponseEntity.ok(saved);
    }


    @PostMapping("/2")
    public ResponseEntity<?> saveStep2(@Valid @RequestBody com._projects.registration.dto.core.Step2DTO dto, @AuthenticationPrincipal User user) {
        Long agentId = user.getRole().name().equals("AGENT") ? user.getId() : null;
        StepRegistration saved = service.saveOrUpdateStep(user.getId(), 2, objectMapper.convertValue(dto, java.util.Map.class), agentId);
        return ResponseEntity.ok(saved);
    }

    @GetMapping("/{number}")
    @PreAuthorize("hasAnyRole('ADMIN', 'AGENT', 'CANDIDATE')")
    public ResponseEntity<?> getStep(@PathVariable int number, @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(service.getStepByUserAndNumber(user.getId(), number));
    }

    @GetMapping("/progress")
    @PreAuthorize("hasAnyRole('ADMIN', 'AGENT', 'CANDIDATE')")
    public ResponseEntity<?> getProgress(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(service.getProgress(user.getId()));
    }

    @GetMapping("/{number}/can-modify")
    @PreAuthorize("hasAnyRole('ADMIN', 'AGENT', 'CANDIDATE')")
    public ResponseEntity<Boolean> canModifyStep(@PathVariable int number, @AuthenticationPrincipal User user) {
        boolean canModify = service.canModifyStep(user.getId(), number);
        return ResponseEntity.ok(canModify);
    }

    @PutMapping("/1")
    public ResponseEntity<?> updateStep1(@Valid @RequestBody Step1DTO dto, @AuthenticationPrincipal User user) {
        StepRegistration updated = service.updateStep(user.getId(), 1, objectMapper.convertValue(dto, Map.class));
        return ResponseEntity.ok(updated);
    }

    @PutMapping("/3")
    public ResponseEntity<?> updateStep3(@Valid @RequestBody Step3DTO dto, @AuthenticationPrincipal User user) {
        StepRegistration updated = service.updateStep(user.getId(), 3, objectMapper.convertValue(dto, Map.class));
        return ResponseEntity.ok(updated);
    }

    @PutMapping("/2")
    public ResponseEntity<?> updateStep2(@Valid @RequestBody com._projects.registration.dto.core.Step2DTO dto, @AuthenticationPrincipal com._projects.registration.model.security.User user) {
        StepRegistration updated = service.updateStep(user.getId(), 2, objectMapper.convertValue(dto, java.util.Map.class));
        return ResponseEntity.ok(updated);
    }
    @GetMapping("/submission-status")
    public ResponseEntity<SubmissionStatusDTO> getSubmissionStatus(@AuthenticationPrincipal User user) {
        SubmissionStatusDTO status = service.getSubmissionStatus(user.getId());
        return ResponseEntity.ok(status);
    }

    @PostMapping("/submit")
    public ResponseEntity<ApplicationSubmissionResponseDTO> submitApplication(@AuthenticationPrincipal User user) {
        ApplicationSubmissionResponseDTO response = service.submitApplication(user.getId());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/all-validated")
    public ResponseEntity<?> getAllValidated(@AuthenticationPrincipal User user) {
        var application = service.getApplicationByUserId(user.getId());
        if (application == null) {
            return ResponseEntity.ok(java.util.Collections.emptyList());
        }
        var steps = application.getSteps().stream()
            .filter(s -> s.getStatus() == com._projects.registration.model.core.enums.StepStatus.VALIDATED)
            .toList();
        return ResponseEntity.ok(steps);
    }

    @PatchMapping("/4")
    public ResponseEntity<?> completeStep4(@AuthenticationPrincipal User user) {
        service.markStepAsValidated(user.getId(), 4);
        return ResponseEntity.ok("Step 4 marked as completed");
    }
}
