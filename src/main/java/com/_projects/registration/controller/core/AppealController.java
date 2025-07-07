package com._projects.registration.controller.core;

import com._projects.registration.service.core.AppealService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("${api.prefix}/appeals")
@RequiredArgsConstructor
public class AppealController {
    private final AppealService appealService;

    @PostMapping("/submit")
    @PreAuthorize("hasRole('CANDIDATE')")
    public ResponseEntity<?> submitAppeal(@AuthenticationPrincipal com._projects.registration.model.security.User user,
                                          @RequestParam String reason) {
        appealService.submitAppeal(user.getId(), reason);
        return ResponseEntity.ok("Appeal submitted successfully.");
    }

    @PostMapping("/{applicationId}/respond")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> respondToAppeal(@PathVariable Long applicationId,
                                             @RequestParam String response,
                                             @RequestParam boolean approved) {
        appealService.respondToAppeal(applicationId, response, approved);
        return ResponseEntity.ok("Appeal response processed.");
    }
} 