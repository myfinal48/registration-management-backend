package com._projects.registration.controller.core;

import com._projects.registration.exceptions.ApiException;
import com._projects.registration.model.core.enums.ApplicationStatus;
import com._projects.registration.dto.core.ApplicationValidationRequestDTO;

import java.util.List;
import com._projects.registration.dto.core.ApplicationRequestDTO;
import com._projects.registration.dto.core.ApplicationResponseDTO;
import com._projects.registration.model.security.User;
import com._projects.registration.service.core.ApplicationServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;

@RestController
@RequestMapping("${api.prefix}/applications")
@RequiredArgsConstructor
public class ApplicationController {
    private final ApplicationServiceImpl service;

    // Optional: endpoint for admin to revert to IN_PROGRESS
    @PostMapping("/revert/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
        summary = "Revert application status to IN_PROGRESS (ADMIN only)",
        description = "Permet à un administrateur de remettre une candidature à l'état IN_PROGRESS. Accessible uniquement aux administrateurs."
    )
    public ResponseEntity<String> revertToInProgress(@PathVariable Long userId) {
        service.revertToInProgress(userId);
        return ResponseEntity.ok("Status reverted to IN_PROGRESS");
    }

    // Admin endpoint to reset all steps to IN_PROGRESS for a candidate
    @PostMapping("/reset-steps/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
        summary = "Reset all steps to IN_PROGRESS for a candidate (ADMIN only)",
        description = "Permet à un administrateur de réinitialiser toutes les étapes d'une candidature à IN_PROGRESS. Accessible uniquement aux administrateurs."
    )
    public ResponseEntity<String> resetAllStepsToInProgress(@PathVariable Long userId) {
        service.resetAllStepsToInProgress(userId);
        return ResponseEntity.ok("All steps reset to IN_PROGRESS");
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
        summary = "Get all applications by status (ADMIN only)",
        description = "Returns the list of all applications filtered by status. Accessible uniquement aux utilisateurs ayant le rôle ADMIN. Les agents et candidats n'ont pas accès à cette ressource."
    )
    public ResponseEntity<List<ApplicationResponseDTO>> getAllByStatus(
        @Parameter(
            name = "status",
            description = "Status to filter applications",
            in = ParameterIn.QUERY,
            required = false,
            example = "IN_PROGRESS",
            allowEmptyValue = true,
            schema = @io.swagger.v3.oas.annotations.media.Schema(
                allowableValues = {"IN_PROGRESS", "SUBMITTED", "APPROVED", "REJECTED", "PAID"}
            )
        )
        @RequestParam(required = false) String status
    ) {
        if (status != null) {
            return ResponseEntity.ok(service.getAllByStatus(ApplicationStatus.valueOf(status)));
        } else {
            return ResponseEntity.ok(service.getAll());
        }
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'AGENT')")
    @Operation(
        summary = "Get application by ID (ADMIN/AGENT only)",
        description = "Retourne une candidature par son ID. Accessible uniquement aux administrateurs et agents."
    )
    public ResponseEntity<ApplicationResponseDTO> getById(@PathVariable Long id) {
        ApplicationResponseDTO dto = service.getById(id);
        if (dto == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(dto);
    }

    // GET /applications/candidate/{id} for admin - Get all applications of a candidate by userId
    @GetMapping("/candidate/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
        summary = "Get all applications of a candidate by userId (ADMIN only)",
        description = "Permet à un administrateur de consulter toutes les candidatures d'un candidat par son userId. Accessible uniquement aux administrateurs."
    )
    public ResponseEntity<List<ApplicationResponseDTO>> getApplicationsByCandidateUserId(@PathVariable Long id) {
        var applications = service.getApplicationsByCandidate(id);
        return ResponseEntity.ok(applications);
    }

    // POST /applications - Create and submit a new application for a candidate
    @PostMapping
    @PreAuthorize("hasRole('CANDIDATE')")
    @Operation(
        summary = "Create a new application (CANDIDATE only)",
        description = "Permet à un candidat de créer et soumettre une nouvelle candidature. Accessible uniquement aux candidats."
    )
    public ResponseEntity<ApplicationResponseDTO> createApplication(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody ApplicationRequestDTO request) {
        ApplicationResponseDTO application = service.createApplication(
            request.getUserId(),
            request.getSessionId()
        );
        return ResponseEntity.ok(application);
    }

    // GET /applications/mine - Get candidate's own applications
    @GetMapping("/mine")
    @PreAuthorize("hasRole('CANDIDATE')")
    @Operation(
        summary = "Get all applications of the authenticated candidate (CANDIDATE only)",
        description = "Retourne toutes les candidatures du candidat authentifié. Accessible uniquement aux candidats."
    )
    public ResponseEntity<List<ApplicationResponseDTO>> getMyApplications(@AuthenticationPrincipal User user) {
        try {
            var applications = service.getApplicationsByCandidate(user.getId());
            return ResponseEntity.ok(applications);
        } catch (Exception e) {
            e.printStackTrace(); // Log l'erreur pour debug
            return ResponseEntity.ok(java.util.Collections.emptyList());
        }
    }

    @GetMapping("/mine/session/{sessionId}")
    @PreAuthorize("hasRole('CANDIDATE')")
    @Operation(
        summary = "Get candidate's application for a specific session (CANDIDATE only)",
        description = "Retourne la candidature du candidat authentifié pour une session donnée. Accessible uniquement aux candidats."
    )
    public ResponseEntity<ApplicationResponseDTO> getMyApplicationForSession(
            @AuthenticationPrincipal User user,
            @PathVariable Long sessionId) {
        ApplicationResponseDTO application = service.getApplicationByUserAndSession(user.getId(), sessionId);
        if (application == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(application);
    }

    @PostMapping("/submit/{id}")
    @PreAuthorize("hasRole('CANDIDATE')")
    @Operation(
        summary = "Submit the candidate's application (CANDIDATE only)",
        description = "Permet à un candidat de soumettre sa candidature après vérification de la complétude. Accessible uniquement aux candidats."
    )
    public ResponseEntity<String> submitApplication(
            @PathVariable Long id,
            @RequestParam Long primaryMajorId,
            @RequestParam(required = false) Long secondaryMajorId) {
        try {
            service.submitApplication(id, primaryMajorId, secondaryMajorId);
            return ResponseEntity.ok("Application submitted successfully");
        } catch (ApiException e) {
            return ResponseEntity.status(e.getStatus()).body(e.getMessage());
        }
    }

    @PostMapping("/force-submit/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
        summary = "Force submit application without validation (ADMIN only)",
        description = "Permet à un administrateur de forcer la soumission d'une candidature même si les conditions ne sont pas remplies. Accessible uniquement aux administrateurs."
    )
    public ResponseEntity<String> forceSubmitApplication(
            @PathVariable Long id,
            @RequestParam Long primaryMajorId,
            @RequestParam(required = false) Long secondaryMajorId) {
        try {
            service.forceSubmitApplication(id, primaryMajorId, secondaryMajorId);
            return ResponseEntity.ok("Application force submitted successfully");
        } catch (ApiException e) {
            return ResponseEntity.status(e.getStatus()).body(e.getMessage());
        }
    }


    // GET /applications/assigned - Get applications assigned to the agent
    @GetMapping("/assigned")
    @PreAuthorize("hasRole('AGENT')")
    @Operation(
        summary = "Get applications assigned to the authenticated agent (AGENT only)",
        description = "Retourne la liste des candidatures assignées à l'agent authentifié. Accessible uniquement aux agents."
    )
    public ResponseEntity<List<ApplicationResponseDTO>> getAssignedApplications(@AuthenticationPrincipal User user) {
        var applications = service.getApplicationsByAgent(user.getId());
        return ResponseEntity.ok(applications);
    }

    // PATCH /applications/{id}/assign-agent - Assign agent to application (admin only)
    @PatchMapping("/{id}/assign-agent")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
        summary = "Assign an agent to an application (ADMIN only)",
        description = "Permet à un administrateur d'assigner un agent à une candidature. Accessible uniquement aux administrateurs."
    )
    public ResponseEntity<String> assignAgentToApplication(
            @PathVariable Long id,
            @RequestParam Long agentId) {
        service.assignAgentToApplication(id, agentId);
        return ResponseEntity.ok("Agent assigned successfully");
    }

    // PATCH /applications/{id}/reassign-agent - Réattribution manuelle d'un agent (admin only)
    @PatchMapping("/{id}/reassign-agent")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
        summary = "Reassign an agent to an application (ADMIN only)",
        description = "Permet à un administrateur de réassigner un agent à une candidature. Accessible uniquement aux administrateurs."
    )
    public ResponseEntity<String> reassignAgentToApplication(
            @PathVariable Long id,
            @RequestParam Long newAgentId) {
        service.reassignAgentToApplication(id, newAgentId);
        return ResponseEntity.ok("Agent reassigned successfully");
    }

    @PatchMapping("/{id}/validate")
    @PreAuthorize("hasRole('AGENT')")
    @Operation(
        summary = "Validate or reject an application (AGENT only)",
        description = "Allows an agent to validate or reject an application, changing its status to APPROVED or REJECTED. A comment is required for rejection."
    )
    public ResponseEntity<String> validateOrRejectApplication(
            @PathVariable Long id,
            @Valid @RequestBody ApplicationValidationRequestDTO request,
            @AuthenticationPrincipal User user) {
        try {
            service.validateOrRejectApplication(id, user.getId(), request.getStatus(), request.getComment());
            String action = request.getStatus() == ApplicationStatus.APPROVED ? "validated" : "rejected";
            return ResponseEntity.ok("Application " + action + " successfully");
        } catch (ApiException e) {
            return ResponseEntity.status(e.getStatus()).body(e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CANDIDATE')")
    @Operation(
        summary = "Delete an application by ID (ADMIN or CANDIDATE)",
        description = "Permet à un administrateur de supprimer n'importe quelle candidature, ou à un candidat de supprimer uniquement la sienne."
    )
    public ResponseEntity<String> deleteApplication(
            @PathVariable Long id,
            @AuthenticationPrincipal User user) {
        ApplicationResponseDTO application = service.getById(id);
        if (application == null) {
            return ResponseEntity.notFound().build();
        }
        boolean isAdmin = user.getRole().name().equals("ADMIN");
        boolean isOwner = application.getUserId().equals(user.getId());
        if (!isAdmin && !isOwner) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Access denied");
        }
        service.deleteById(id);
        return ResponseEntity.ok("Application deleted successfully");
    }
}