package com._projects.registration.controller.core;

import com._projects.registration.exceptions.ApiException;
import com._projects.registration.dto.core.SubmissionStatusDTO;
import com._projects.registration.service.core.StepRegistrationService;
import com._projects.registration.mapper.core.StepRegistrationMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import com._projects.registration.model.security.Role;
import com._projects.registration.model.security.User;
import com._projects.registration.dto.core.Step1DTO;

import com._projects.registration.dto.core.Step3DTO;
import com._projects.registration.dto.core.StepRegistrationDTO;
import jakarta.validation.Valid;
import com._projects.registration.model.core.StepRegistration;
import com._projects.registration.dto.core.ApplicationSubmissionResponseDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import com._projects.registration.dto.core.StepValidationRequestDTO;

@RestController
@RequestMapping("${api.prefix}/steps")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "step-registration-controller", description = "API for the management of registration steps. Allows candidates to save, modify and view the different steps of their registration process.")
public class StepRegistrationController {

    private final StepRegistrationService service;
    private final StepRegistrationMapper mapper;
    private final ObjectMapper objectMapper;

    @PostMapping("/1")
    @PreAuthorize("hasRole('CANDIDATE')")
    @Operation(
        summary = "Save step 1 data",
        description = "Save or update the candidate's personal information (step 1 of the registration process). Accessible only to candidates."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Step 1 data saved successfully",
                    content = @Content(schema = @Schema(implementation = StepRegistrationDTO.class))),
        @ApiResponse(responseCode = "400", description = "Invalid data provided"),
        @ApiResponse(responseCode = "403", description = "Access denied - Only candidates can access this resource"),
        @ApiResponse(responseCode = "409", description = "Step already validated and cannot be modified")
    })
    public ResponseEntity<StepRegistrationDTO> saveStep1(
            @Parameter(description = "Step 1 data (personal information)", required = true)
            @Valid @RequestBody Step1DTO dto, 
            @AuthenticationPrincipal User user) {
        
        log.info("Sauvegarde de l'étape 1 pour l'utilisateur: {}", user.getId());
        
        Long agentId = user.getRole().equals(Role.AGENT) ? user.getId() : null;
        StepRegistration saved = service.saveOrUpdateStep1(user.getId(), dto, agentId);
        
        return ResponseEntity.ok(mapper.toDto(saved));
    }

    @PostMapping("/3")
    @Operation(
        summary = "Save step 3 data",
        description = "Save the data of step 3 of the registration process"
    )
    public ResponseEntity<StepRegistrationDTO> saveStep3(@Valid @RequestBody Step3DTO dto, @AuthenticationPrincipal User user) {
        Long agentId = user.getRole() == Role.AGENT ? user.getId() : null;
        StepRegistration saved = service.saveOrUpdateStep(user.getId(), 3, objectMapper.convertValue(dto, Map.class), agentId);
        return ResponseEntity.ok(mapper.toDto(saved));
    }


    @PostMapping("/2")
    @Operation(
        summary = "Save step 2 data",
        description = "Save the data of step 2 of the registration process"
    )
    public ResponseEntity<StepRegistrationDTO> saveStep2(@Valid @RequestBody com._projects.registration.dto.core.Step2DTO dto, @AuthenticationPrincipal User user) {
        Long agentId = user.getRole() == Role.AGENT ? user.getId() : null;
        StepRegistration saved = service.saveOrUpdateStep(user.getId(), 2, objectMapper.convertValue(dto, Map.class), agentId);
        return ResponseEntity.ok(mapper.toDto(saved));
    }

    @GetMapping("/{number}")
    @PreAuthorize("hasAnyRole('ADMIN', 'AGENT', 'CANDIDATE')")
    @Operation(
        summary = "Get step data",
        description = "Retrieve the data of a specific step of the registration process"
    )
        public ResponseEntity<Object> getStep(@PathVariable int number, @AuthenticationPrincipal User user) {
        try {
            StepRegistration step = service.getStepByUserAndNumber(user.getId(), number);
            if (step == null) {
                return ResponseEntity.notFound().build();
            }
            StepRegistrationDTO dto = convertToDTO(step);
            log.info("Returning step {} data: {}", number, dto);
            return ResponseEntity.ok(dto);
        } catch (ApiException e) {
            log.error("Error getting step {}: {}", number, e.getMessage());
            return ResponseEntity.status(e.getStatus()).body(e.getMessage());
        } catch (Exception e) {
            log.error("Unexpected error getting step {}: {}", number, e.getMessage(), e);
            return ResponseEntity.status(500).body("Internal server error");
        }
    }

    @GetMapping("/progress")
    @PreAuthorize("hasAnyRole('ADMIN', 'AGENT', 'CANDIDATE')")
    @Operation(
        summary = "Get registration progress",
        description = "Retrieve the progress of the registration process"
    )
        public ResponseEntity<Object> getProgress(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(service.getProgress(user.getId()));
    }

    @GetMapping("/{number}/can-modify")
    @PreAuthorize("hasAnyRole('ADMIN', 'AGENT', 'CANDIDATE')")
    @Operation(
        summary = "Check if step can be modified",
        description = "Check if a step can be modified"
    )
    public ResponseEntity<Boolean> canModifyStep(@PathVariable int number, @AuthenticationPrincipal User user) {
        boolean canModify = service.canModifyStep(user.getId(), number);
        return ResponseEntity.ok(canModify);
    }

    @PutMapping("/1")
    @Operation(
        summary = "Update step 1 data",
        description = "Update the data of step 1 of the registration process"
    )
    public ResponseEntity<StepRegistrationDTO> updateStep1(@Valid @RequestBody Step1DTO dto, @AuthenticationPrincipal User user) {
        StepRegistration updated = service.updateStep1(user.getId(), dto);
        return ResponseEntity.ok(mapper.toDto(updated));
    }

    @PutMapping("/3")
    @Operation(
        summary = "Update step 3 data",
        description = "Update the data of step 3 of the registration process"
    )
    public ResponseEntity<StepRegistrationDTO> updateStep3(@Valid @RequestBody Step3DTO dto, @AuthenticationPrincipal User user) {
        StepRegistration updated = service.updateStep(user.getId(), 3, objectMapper.convertValue(dto, Map.class));
        return ResponseEntity.ok(mapper.toDto(updated));
    }

    @PutMapping("/2")
    @Operation(
        summary = "Update step 2 data",
        description = "Update the data of step 2 of the registration process"
    )
    public ResponseEntity<StepRegistrationDTO> updateStep2(@Valid @RequestBody com._projects.registration.dto.core.Step2DTO dto, @AuthenticationPrincipal User user) {
        StepRegistration updated = service.updateStep(user.getId(), 2, objectMapper.convertValue(dto, Map.class));
        return ResponseEntity.ok(mapper.toDto(updated));
    }
    @GetMapping("/submission-status")
    @Operation(
        summary = "Get submission status",
        description = "Retrieve the submission status of the registration application"
    )
    public ResponseEntity<SubmissionStatusDTO> getSubmissionStatus(@AuthenticationPrincipal User user) {
        SubmissionStatusDTO status = service.getSubmissionStatus(user.getId());
        return ResponseEntity.ok(status);
    }

    @PostMapping("/submit")
    @Operation(
        summary = "Submit application",
        description = "Submit the registration application for validation"
    )
    public ResponseEntity<ApplicationSubmissionResponseDTO> submitApplication(@AuthenticationPrincipal User user) {
        ApplicationSubmissionResponseDTO response = service.submitApplication(user.getId());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/id/{stepId}")
    @Operation(
        summary = "Get step by ID",
        description = "Retrieve the data of a specific step of the registration process using its unique ID"
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Step retrieved successfully",
                    content = @Content(schema = @Schema(implementation = StepRegistrationDTO.class))),
        @ApiResponse(responseCode = "403", description = "Access denied - Candidates can only access their own steps"),
        @ApiResponse(responseCode = "404", description = "Étape non trouvée")
    })
    public ResponseEntity<StepRegistrationDTO> getStepById(@PathVariable Long stepId, @AuthenticationPrincipal User user) {
        StepRegistration step = service.getStepById(stepId);
        if (step == null) {
            throw new ApiException("Step not found", HttpStatus.NOT_FOUND);
        }
        if (user.getRole() == Role.CANDIDATE && !step.getApplication().getUser().getId().equals(user.getId())) {
            throw new ApiException("Access denied", HttpStatus.FORBIDDEN);
        }
        return ResponseEntity.ok(convertToDTO(step));
    }

    @GetMapping("/all-validated")
    @Operation(
        summary = "Get all validated steps",
        description = "Retrieve all validated steps of the registration process"
    )
    public ResponseEntity<List<StepRegistrationDTO>> getAllValidated(@AuthenticationPrincipal User user) {
        List<StepRegistrationDTO> validatedSteps = service.getAllValidatedStepsByUserId(user.getId());
        return ResponseEntity.ok(validatedSteps);
    }

    @PatchMapping("/4")
    @Operation(
        summary = "Complete step 4",
        description = "Mark step 4 as completed"
    )
    public ResponseEntity<StepRegistrationDTO> completeStep4(@AuthenticationPrincipal User user) {
        StepRegistration step = service.markStepAsValidated(user.getId(), 4);
        return ResponseEntity.ok(convertToDTO(step));
    }

    /**
     * Converts a StepRegistration entity to a StepRegistrationDTO
     * @param step The StepRegistration entity to convert
     * @return The converted StepRegistrationDTO
     */
    @PatchMapping("/{stepId}/validate")
    @PreAuthorize("hasRole('AGENT')")
    @Operation(
        summary = "Validate or reject a registration step",
        description = "Allows an agent to validate or reject a specific registration step. A comment is required for rejection."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Step status updated successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid request, e.g., missing comment for rejection"),
        @ApiResponse(responseCode = "403", description = "Forbidden - Only agents can perform this action"),
        @ApiResponse(responseCode = "404", description = "Step not found")
    })
    public ResponseEntity<StepRegistrationDTO> validateOrRejectStep(
            @PathVariable Long stepId,
            @Valid @RequestBody StepValidationRequestDTO validationRequest,
            @AuthenticationPrincipal User user) {
        StepRegistration updatedStep = service.validateOrRejectStep(stepId, validationRequest.getStatus(), validationRequest.getComment(), user);
        return ResponseEntity.ok(convertToDTO(updatedStep));
    }

    private StepRegistrationDTO convertToDTO(StepRegistration step) {
        if (step == null) {
            return null;
        }
        
        StepRegistrationDTO dto = new StepRegistrationDTO();
        dto.setId(step.getId());
        dto.setStepNumber(step.getStepNumber());
        dto.setStatus(step.getStatus());
        dto.setLastModifiedDate(step.getLastModifiedDate());
        dto.setVersion(step.getVersion());
        dto.setValidationComment(step.getValidationComment());
        try {
            dto.setDataObject(step.getDataObject());
        } catch (IOException e) {
            dto.setDataObject(null);
        }
        if (step.getApplication() != null) {
            dto.setApplicationId(step.getApplication().getId());
        }
        return dto;
    }
}