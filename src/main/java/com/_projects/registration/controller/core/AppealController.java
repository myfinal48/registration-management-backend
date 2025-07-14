package com._projects.registration.controller.core;

import com._projects.registration.service.core.AppealService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import com._projects.registration.dto.core.SubmitAppealRequestDTO;
import com._projects.registration.dto.core.RespondToAppealRequestDTO;
import com._projects.registration.response.ApiResponse;
import jakarta.validation.Valid;
import com._projects.registration.dto.core.AppealResponseDTO;

@RestController
@RequestMapping("${api.prefix}/appeals")
@RequiredArgsConstructor
public class AppealController {
    private final AppealService appealService;

    @PostMapping("/submit")
    @PreAuthorize("hasRole('CANDIDATE')")
    public ResponseEntity<ApiResponse> submitAppeal(
            @AuthenticationPrincipal com._projects.registration.model.security.User user,
            @Valid @RequestBody SubmitAppealRequestDTO requestDTO) {
        AppealResponseDTO dto = appealService.submitAppeal(
            user.getId(),
            requestDTO.getReason(),
            requestDTO.getStepId(),
            requestDTO.getDocumentIds(),
            user
        );
        return ResponseEntity.ok(new ApiResponse("Appeal submitted successfully.", dto));
    }

    @PostMapping("/{applicationId}/respond")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse> respondToAppeal(
            @PathVariable Long applicationId,
            @Valid @RequestBody RespondToAppealRequestDTO requestDTO,
            @AuthenticationPrincipal com._projects.registration.model.security.User user) {
        AppealResponseDTO dto = appealService.respondToAppeal(applicationId, requestDTO.getResponse(), requestDTO.isApproved(), user);
        return ResponseEntity.ok(new ApiResponse("Appeal response processed.", dto));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'AGENT')")
    public ResponseEntity<?> getAll() {
        return ResponseEntity.ok(appealService.getAll());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'AGENT')")
    public ResponseEntity<?> getById(@PathVariable Long id) {
        return ResponseEntity.ok(appealService.getById(id));
    }

    // GET /appeals/mine - Get candidate's own appeals
    @GetMapping("/mine")
    @PreAuthorize("hasRole('CANDIDATE')")
    public ResponseEntity<?> getMyAppeals(@AuthenticationPrincipal com._projects.registration.model.security.User user) {
        var appeals = appealService.getAppealsByCandidate(user.getId());
        return ResponseEntity.ok(appeals);
    }
}