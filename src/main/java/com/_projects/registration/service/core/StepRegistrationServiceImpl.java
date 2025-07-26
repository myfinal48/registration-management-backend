package com._projects.registration.service.core;

import com._projects.registration.dto.audit.AuditLogRequestDTO;
import com._projects.registration.dto.core.*;
import com._projects.registration.exceptions.ResourceNotFoundException;
import com._projects.registration.exceptions.StepModificationNotAllowedException;
import com._projects.registration.exceptions.StepRegistrationException;
import com._projects.registration.model.audit.ActionType;
import com._projects.registration.model.core.Application;
import com._projects.registration.model.core.StepRegistration;
import com._projects.registration.model.core.enums.ApplicationStatus;
import com._projects.registration.model.core.enums.StepStatus;
import com._projects.registration.model.security.User;
import com._projects.registration.repository.core.ApplicationRepository;
import com._projects.registration.repository.core.StepRegistrationRepository;
import com._projects.registration.repository.security.UserRepository;
import com._projects.registration.service.audit.AuditLogService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import com.fasterxml.jackson.core.type.TypeReference;
import java.util.Map;

@Service
@Slf4j
@RequiredArgsConstructor
@Transactional
public class StepRegistrationServiceImpl implements StepRegistrationService {

    private static final String STEP_REGISTRATION_TARGET = "StepRegistration";

    private final StepRegistrationRepository stepRepo;
    private final ApplicationRepository applicationRepo;
    private final UserRepository userRepo;
    private final AuditLogService auditLogService;
    private final ObjectMapper objectMapper;

    @Override
    public StepRegistration submitStep(Long userId, int stepNumber) {
        Application application = getOrCreateApplication(userId, false);
        StepRegistration step = getStepByUserAndNumber(userId, stepNumber);

        if (!step.getStatus().equals(StepStatus.IN_PROGRESS) && !step.getStatus().equals(StepStatus.REJECTED)) {
            throw new StepModificationNotAllowedException("Step " + stepNumber + " cannot be submitted in its current state: " + step.getStatus());
        }

                if (stepNumber == 4) {
            step.setStatus(StepStatus.IN_PROGRESS); // For step 4, status remains IN_PROGRESS
        } else {
            step.setStatus(StepStatus.SUBMITTED);
        }
        step.setLastModifiedDate(LocalDateTime.now());

        StepRegistration savedStep = stepRepo.save(step);

        logAuditEvent(userId, ActionType.STEP_SUBMITTED, savedStep.getId(),
                String.format("User submitted step %d for application %d", stepNumber, application.getId()));

        return savedStep;
    }

    @Override
    public StepRegistration validateStep(Long userId, int stepNumber, Long agentId) {
        return updateStepStatus(userId, stepNumber, StepStatus.VALIDATED, null, agentId);
    }

    @Override
    public StepRegistration rejectStep(Long userId, int stepNumber, String reason, Long agentId) {
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("Rejection reason cannot be blank.");
        }
        return updateStepStatus(userId, stepNumber, StepStatus.REJECTED, reason, agentId);
    }

    @Override
    public StepRegistration appealStep(Long userId, int stepNumber, String appealComment) {
        StepRegistration step = getStepByUserAndNumber(userId, stepNumber);
        if (!step.getStatus().equals(StepStatus.REJECTED)) {
            throw new StepModificationNotAllowedException("Only rejected steps can be appealed.");
        }

        step.setStatus(StepStatus.APPEAL);
        step.setLastModifiedDate(LocalDateTime.now());
        step.setAppealComment(appealComment);

        StepRegistration savedStep = stepRepo.save(step);

        logAuditEvent(userId, ActionType.STEP_APPEALED, savedStep.getId(),
                String.format("User appealed step %d with comment: %s", stepNumber, appealComment));

        return savedStep;
    }

    private StepRegistration updateStepStatus(Long userId, int stepNumber, StepStatus newStatus, String comment, Long agentId) {
        StepRegistration step = getStepByUserAndNumber(userId, stepNumber);
        if (step.getStatus() != StepStatus.SUBMITTED && step.getStatus() != StepStatus.APPEAL) {
            throw new StepModificationNotAllowedException("Step " + stepNumber + " cannot be validated or rejected in its current state: " + step.getStatus());
        }

        User agent = userRepo.findById(agentId).orElseThrow(() -> new ResourceNotFoundException("Agent not found with id: " + agentId));

        step.setStatus(newStatus);
        step.setValidationComment(comment);
        step.setValidator(agent);
        step.setLastModifiedDate(LocalDateTime.now());

        StepRegistration savedStep = stepRepo.save(step);

        ActionType action = newStatus == StepStatus.VALIDATED ? ActionType.STEP_VALIDATED : ActionType.STEP_REJECTED;
        String details = String.format("Agent %d %s step %d for user %d. Reason: %s", agentId, newStatus.name().toLowerCase(), stepNumber, userId, comment);
        logAuditEvent(agentId, action, savedStep.getId(), details);

        return savedStep;
    }

    @Override
    public StepRegistration saveOrUpdateStep(Long userId, int stepNumber, Map<String, Object> data, Long agentId) {
        Application application = getOrCreateApplication(userId, true);

        if (agentId != null && !application.getUser().getId().equals(userId)) {
            throw new StepRegistrationException("User is not authorized to modify this application", null);
        }

        StepRegistration step = stepRepo.findByApplication(application)
            .stream()
            .filter(s -> s.getStepNumber() == stepNumber)
            .findFirst()
            .orElseGet(() -> {
                StepRegistration newStep = new StepRegistration(stepNumber, application);
                newStep.setStatus(StepStatus.IN_PROGRESS);
                return stepRepo.save(newStep);
            });

        try {
            step.setData(objectMapper.writeValueAsString(data));
        } catch (JsonProcessingException e) {
            throw new StepRegistrationException("Error processing step data", e);
        }
        return stepRepo.save(step);
    }

    @Override
    public StepRegistration updateStep(Long userId, int stepNumber, Map<String, Object> data) {
        if (userId == null || userId <= 0) {
            throw new StepRegistrationException("Invalid userId", null);
        }
        if (stepNumber <= 0) {
            throw new StepRegistrationException("Invalid step number", null);
        }
        if (data == null) {
            throw new StepRegistrationException("Step data cannot be null", null);
        }
        if (!canModifyStep(userId, stepNumber)) {
            throw new StepModificationNotAllowedException(
                "Step " + stepNumber + " cannot be updated because it is already validated/rejected or the application is approved/submitted");
        }

        StepRegistration step = getStepByUserAndNumber(userId, stepNumber);
        step.setLastModifiedDate(LocalDateTime.now());
        
        // Ensure we preserve existing data if partial update
        if (step.getData() != null && !step.getData().isEmpty()) {
            try {
                Map<String, Object> existingData = objectMapper.readValue(step.getData(), new TypeReference<Map<String, Object>>(){});
                existingData.putAll(data);
                step.setData(objectMapper.writeValueAsString(existingData));
            } catch (JsonProcessingException e) {
                throw new StepRegistrationException("Error processing step data", e);
            }
        } else {
            try {
                step.setData(objectMapper.writeValueAsString(data));
            } catch (JsonProcessingException e) {
                throw new StepRegistrationException("Error processing step data", e);
            }
        }
        
        return stepRepo.save(step);
    }


    @Override
    public StepRegistration getStepByUserAndNumber(Long userId, int stepNumber) {
        Application application = getOrCreateApplication(userId, true);
        return stepRepo.findByApplication(application)
                .stream()
                .filter(s -> s.getStepNumber() == stepNumber)
                .findFirst()
                .orElseGet(() -> {
                    StepRegistration newStep = new StepRegistration(stepNumber, application);
                    newStep.setStatus(StepStatus.IN_PROGRESS);
                    return stepRepo.save(newStep);
                });
    }

    private Application getOrCreateApplication(Long userId, boolean createIfNotFound) {
        return applicationRepo.findAllByUserId(userId).stream().findFirst().or(() -> {
            if (createIfNotFound) {
                User user = userRepo.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));
                Application newApplication = new Application();
                newApplication.setUser(user);
                return java.util.Optional.of(applicationRepo.save(newApplication));
            } else {
                return java.util.Optional.empty();
            }
        }).orElseThrow(() -> new ResourceNotFoundException("No application found for user " + userId));
    }

    @Override
    public boolean canModifyStep(Long userId, int stepNumber) {
        try {
            Application application = getApplicationByUserId(userId);
            if (application != null && (application.getApplicationStatus() == ApplicationStatus.APPROVED || application.getApplicationStatus() == ApplicationStatus.SUBMITTED)) {
                return false;
            }
            StepRegistration step = getStepByUserAndNumber(userId, stepNumber);
            return step.getStatus() != StepStatus.VALIDATED;
        } catch (ResourceNotFoundException e) {
            return true; // Application or step doesn't exist, so it can be created/modified
        }
    }

    @Override
    public Application getApplicationByUserId(Long userId) {
        return applicationRepo.findAllByUserId(userId).stream().findFirst().orElse(null);
    }

    private void logAuditEvent(Long userId, ActionType actionType, Long targetId, String details) {
        User user = userRepo.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));
        AuditLogRequestDTO auditLog = new AuditLogRequestDTO();
        auditLog.setUserId(userId);
        auditLog.setUserRole(user.getRole().name());
        auditLog.setActionType(actionType);
        auditLog.setTarget(STEP_REGISTRATION_TARGET);
        auditLog.setTargetId(targetId);
        auditLog.setSuccess(true);
        auditLog.setDetails(details);
        auditLogService.log(auditLog);
    }

    // Dummy implementations for other interface methods to ensure compilation
    @Override
    public void saveCompleteForm(Long userId, RegistrationFormDTO form) {}
    @Override
    public StepRegistration saveOrUpdateStep1(Long userId, Step1DTO dto, Long agentId) {
        // The agentId is not used for now, but could be used for logging or authorization.
        return updateStep1(userId, dto);
    }
    @Override
    public StepRegistration saveOrUpdateStep2(Long userId, Step2DTO dto, Long agentId) { return null; }
    @Override
    public StepRegistration saveOrUpdateStep3(Long userId, Step3DTO dto, Long agentId) { return null; }
    @Override
    public StepRegistration updateStep1(Long userId, Step1DTO dto) {
        Map<String, Object> data = objectMapper.convertValue(dto, new TypeReference<>() {});
        return updateStep(userId, 1, data);
    }
    @Override
    public StepRegistration updateStep2(Long userId, Step2DTO dto) { return null; }
    @Override
    public StepRegistration updateStep3(Long userId, Step3DTO dto) { return null; }
    @Override
    public boolean checkAllStepsValidated(Long userId) { return false; }
    @Override
    public List<StepStatus> getProgress(Long userId) { return Collections.emptyList(); }
    @Override
    public double getProgressPercentage(Long userId) { return 0; }
    @Override
    public List<StepRegistrationDTO> getAllValidatedStepsByUserId(Long userId) { return Collections.emptyList(); }
    @Override
    public boolean isReadyForSubmission(Long userId) { return false; }
    @Override
    public ApplicationSubmissionResponseDTO submitApplication(Long userId) { return null; }
    @Override
    public SubmissionStatusDTO getSubmissionStatus(Long userId) { return null; }
}
