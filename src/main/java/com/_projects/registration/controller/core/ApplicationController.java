package com._projects.registration.controller.core;

import com._projects.registration.exceptions.ApiException;
import com._projects.registration.model.core.enums.ApplicationStatus;
import com._projects.registration.dto.core.ApplicationValidationRequestDTO;
import com._projects.registration.dto.core.ApplicationDetailsDTO;

import java.util.List;
import com._projects.registration.dto.core.ApplicationRequestDTO;
import com._projects.registration.dto.core.ApplicationResponseDTO;
import com._projects.registration.model.security.User;
import com._projects.registration.service.core.ApplicationServiceImpl;
import lombok.RequiredArgsConstructor;
import com._projects.registration.service.audit.AuditLogService;
import com._projects.registration.dto.audit.AuditLogRequestDTO;
import com._projects.registration.model.audit.ActionType;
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
    private final AuditLogService auditLogService;

    @PostMapping("/revert/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
        summary = "Revert application status to IN_PROGRESS (ADMIN only)",
        description = "Allows an administrator to revert an application to the IN_PROGRESS status. Accessible only to administrators."
    )
    public ResponseEntity<String> revertToInProgress(@PathVariable Long userId) {
        service.revertToInProgress(userId);
        return ResponseEntity.ok("Status reverted to IN_PROGRESS");
    }

  // Candidate: get own application by application ID (ownership enforced)
  @GetMapping("/candidate/by-id/{id}")
  @PreAuthorize("hasRole('CANDIDATE')")
  @Operation(
      summary = "Get the authenticated candidate's application by application ID (CANDIDATE only)",
      description = "Returns an application by its ID if it belongs to the authenticated candidate."
  )
  public ResponseEntity<ApplicationResponseDTO> getMyApplicationById(
      @PathVariable Long id,
      @AuthenticationPrincipal User user
  ) {
      ApplicationResponseDTO dto = service.getById(id, true);
      if (dto == null) {
          return ResponseEntity.notFound().build();
      }
      boolean isOwner = dto.getUserId() != null && dto.getUserId().equals(user.getId());
      if (!isOwner) {
          return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
      }
      return ResponseEntity.ok(dto);
  }

    @PostMapping("/reset-steps/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
        summary = "Reset all steps to IN_PROGRESS for a candidate (ADMIN only)",
        description = "Allows an administrator to reset all steps of a candidate's application to IN_PROGRESS. Accessible only to administrators."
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
        @RequestParam(required = false) String status,
        @Parameter(
            name = "includeSteps",
            description = "Whether to include step details in the response",
            in = ParameterIn.QUERY
        )
        @RequestParam(required = false, defaultValue = "false") boolean includeSteps
    ) {
        if (status != null) {
            return ResponseEntity.ok(service.getAllByStatus(ApplicationStatus.valueOf(status), includeSteps));
        } else {
            return ResponseEntity.ok(service.getAll(includeSteps));
        }
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'AGENT')")
    @Operation(
        summary = "Get application by ID (ADMIN/AGENT only)",
        description = "Returns an application by its ID. Accessible only to administrators and agents."
    )
    public ResponseEntity<ApplicationResponseDTO> getById(@PathVariable Long id) {
        ApplicationResponseDTO dto = service.getById(id, true);
        if (dto == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(dto);
    }

    @GetMapping("/candidate/user/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
        summary = "Get all applications of a candidate by userId (ADMIN only)",
        description = "Allows an administrator to view all applications of a candidate by their userId. Accessible only to administrators."
    )
    public ResponseEntity<List<ApplicationResponseDTO>> getApplicationsByCandidateUserId(@PathVariable Long id) {
        var applications = service.getApplicationsByCandidate(id);
        return ResponseEntity.ok(applications);
    }

    @GetMapping("/{id}/details")
    @PreAuthorize("hasAnyRole('ADMIN', 'AGENT')")
    @Operation(
        summary = "Get complete application details by ID (ADMIN/AGENT only)",
        description = "Returns complete application details including user info, steps, documents, and majors. Designed for agent validation workflow."
    )
    public ResponseEntity<ApplicationDetailsDTO> getApplicationDetails(@PathVariable Long id) {
        ApplicationDetailsDTO details = service.getApplicationDetails(id);
        if (details == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(details);
    }

    // Candidate: get own application details (including steps/documents) with ownership enforcement
    @GetMapping("/candidate/{id}/details")
    @PreAuthorize("hasRole('CANDIDATE')")
    @Operation(
        summary = "Get candidate's own application details by application ID (CANDIDATE only)",
        description = "Returns complete application details if the application belongs to the authenticated candidate."
    )
    public ResponseEntity<ApplicationDetailsDTO> getMyApplicationDetails(
            @PathVariable Long id,
            @AuthenticationPrincipal User user) {
        ApplicationDetailsDTO details = service.getApplicationDetails(id);
        if (details == null || details.getApplication() == null) {
            return ResponseEntity.notFound().build();
        }
        if (details.getApplication().getUserId() == null || !details.getApplication().getUserId().equals(user.getId())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return ResponseEntity.ok(details);
    }

    

    @PostMapping
    @PreAuthorize("hasRole('CANDIDATE')")
    @Operation(
        summary = "Create a new application (CANDIDATE only)",
        description = "Allows a candidate to create and submit a new application. Accessible only to candidates."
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

    @GetMapping("/mine")
    @PreAuthorize("hasRole('CANDIDATE')")
    @Operation(
        summary = "Get all applications of the authenticated candidate (CANDIDATE only)",
        description = "Allows a candidate to retrieve all their applications. Accessible only to candidates."
    )
    public ResponseEntity<List<ApplicationResponseDTO>> getMyApplications(@AuthenticationPrincipal User user) {
        try {
            var applications = service.getApplicationsByCandidate(user.getId());
            return ResponseEntity.ok(applications);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.ok(java.util.Collections.emptyList());
        }
    }

    @GetMapping("/mine/session/{sessionId}")
    @PreAuthorize("hasRole('CANDIDATE')")
    @Operation(
        summary = "Get candidate's application for a specific session (CANDIDATE only)",
        description = "Allows a candidate to retrieve their application for a specific session. Accessible only to candidates."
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
        description = "Allows a candidate to submit their application after verifying the completeness. Accessible only to candidates."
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
        description = "Allows an administrator to force the submission of an application even if the conditions are not met. Accessible only to administrators."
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


    @GetMapping("/assigned")
    @PreAuthorize("hasRole('AGENT')")
    @Operation(
        summary = "Get applications assigned to the authenticated agent (AGENT only)",
        description = "Allows an agent to retrieve all applications assigned to them. Accessible only to agents."
    )
    public ResponseEntity<List<ApplicationResponseDTO>> getAssignedApplications(@AuthenticationPrincipal User user) {
        var applications = service.getApplicationsByAgent(user.getId());
        return ResponseEntity.ok(applications);
    }

    @PatchMapping("/{id}/assign-agent")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
        summary = "Assign an agent to an application (ADMIN only)",
        description = "Allows an administrator to assign an agent to an application. Accessible only to administrators."
    )
    public ResponseEntity<String> assignAgentToApplication(
            @PathVariable Long id,
            @RequestParam Long agentId) {
        service.assignAgentToApplication(id, agentId);
        return ResponseEntity.ok("Agent assigned successfully");
    }

    @PatchMapping("/{id}/reassign-agent")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
        summary = "Reassign an agent to an application (ADMIN only)",
        description = "Allows an administrator to reassign an agent to an application. Accessible only to administrators."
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

    @PatchMapping("/{id}/mark-as-paid")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
        summary = "Mark application as paid (ADMIN only)",
        description = "Updates the application status to PAID. Only available to administrators."
    )
    public ResponseEntity<String> markAsPaid(@PathVariable Long id, @AuthenticationPrincipal User user) {
        service.markAsPaid(id);
        try {
            AuditLogRequestDTO logDto = new AuditLogRequestDTO();
            logDto.setUserId(user != null ? user.getId() : null);
            logDto.setUserRole(user != null && user.getRole() != null ? user.getRole().name() : null);
            logDto.setActionType(ActionType.PAYMENT);
            logDto.setTarget("Application");
            logDto.setTargetId(id);
            logDto.setSuccess(true);
            logDto.setDetails("Application marked as paid");
            auditLogService.log(logDto);
        } catch (Exception e) {
            System.err.println("Error logging audit (mark-as-paid): " + e.getMessage());
        }
        return ResponseEntity.ok("Application marked as paid successfully");
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CANDIDATE')")
    @Operation(
        summary = "Delete an application by ID (ADMIN or CANDIDATE)",
        description = "Allows an administrator to delete any application, or a candidate to delete only their own."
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