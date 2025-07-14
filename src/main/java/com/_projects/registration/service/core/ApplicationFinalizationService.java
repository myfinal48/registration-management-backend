package com._projects.registration.service.core;

import com._projects.registration.model.core.CandidateApplication;
import com._projects.registration.model.core.StepRegistration;
import com._projects.registration.model.core.enums.ApplicationStatus;
import com._projects.registration.model.core.enums.DocumentStatus;
import com._projects.registration.model.core.enums.StepStatus;
import com._projects.registration.repository.core.CandidateApplicationRepository;
import com._projects.registration.repository.core.StepRegistrationRepository;
import com._projects.registration.repository.core.UploadedDocumentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import com._projects.registration.exceptions.ApiException;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;
import java.util.List;
import com._projects.registration.service.audit.AuditLogService;
import com._projects.registration.dto.audit.AuditLogRequestDTO;
import com._projects.registration.model.audit.ActionType;
import com._projects.registration.model.security.User;

@Service
@RequiredArgsConstructor
@Slf4j
public class ApplicationFinalizationService {
    private final CandidateApplicationRepository applicationRepo;
    private final StepRegistrationRepository stepRepo;
    private final UploadedDocumentRepository documentRepo;
    private final AuditLogService auditLogService;

    public void submitApplication(Long userId) {
        submitApplication(userId, null);
    }

    public void submitApplication(Long userId, User user) {
        CandidateApplication app = applicationRepo.findByUserId(userId)
                .orElseThrow(() -> new ApiException("Candidate not found", HttpStatus.NOT_FOUND, null));
        if (app.getApplicationStatus() == ApplicationStatus.SUBMITTED) {
            throw new ApiException("The application has already been submitted.", HttpStatus.CONFLICT, null);
        }
        boolean allStepsValid = stepRepo.findByApplicationId(app.getId())
                .stream().allMatch(s -> s.getStatus() == StepStatus.VALIDATED);
        boolean allDocsValid = documentRepo.findByApplicationUserId(userId)
                .stream().allMatch(d -> d.getStatus() == DocumentStatus.VALIDE);
        if (!allStepsValid || !allDocsValid) {
            throw new ApiException("Cannot submit: steps or documents not validated", HttpStatus.BAD_REQUEST, null);
        }
        app.setApplicationStatus(ApplicationStatus.SUBMITTED);
        app.setSubmissionDate(LocalDateTime.now());
        applicationRepo.save(app);
        log.info("Application submitted for userId {}", userId);
        // Audit log
        try {
            AuditLogRequestDTO logDto = new AuditLogRequestDTO();
            logDto.setUserId(user != null ? user.getId() : userId);
            logDto.setUserRole(user != null ? user.getRole().name() : app.getUser().getRole().name());
            logDto.setActionType(ActionType.DOCUMENT_SUBMISSION);
            logDto.setTarget("CandidateApplication");
            logDto.setTargetId(app.getId());
            logDto.setSuccess(true);
            logDto.setDetails("Application submitted");
            auditLogService.log(logDto);
        } catch (Exception e) {
            System.err.println("Erreur lors du logging d'audit (soumission dossier): " + e.getMessage());
        }
    }
    // Optional: method to revert to IN_PROGRESS (admin)
    public void revertToInProgress(Long userId) {
        CandidateApplication app = applicationRepo.findByUserId(userId)
                .orElseThrow(() -> new RuntimeException("Candidate not found"));
        app.setApplicationStatus(ApplicationStatus.IN_PROGRESS);
        applicationRepo.save(app);
        log.info("Application status reverted to IN_PROGRESS for userId {}", userId);
    }

    // Admin method to reset all steps to IN_PROGRESS for a candidate
    public void resetAllStepsToInProgress(Long userId) {
        CandidateApplication app = applicationRepo.findByUserId(userId)
                .orElseThrow(() -> new RuntimeException("Candidate not found"));

        // Reset application status
        app.setApplicationStatus(ApplicationStatus.IN_PROGRESS);
        applicationRepo.save(app);

        // Reset all steps to IN_PROGRESS
        List<StepRegistration> steps = stepRepo.findByApplicationId(app.getId());
        for (StepRegistration step : steps) {
            step.setStatus(StepStatus.IN_PROGRESS);
            step.setLastModifiedDate(LocalDateTime.now());
        }
        stepRepo.saveAll(steps);

        log.info("All steps reset to IN_PROGRESS for userId {}", userId);
    }

    public List<CandidateApplication> getAllByStatus(String status) {
        return applicationRepo.findByApplicationStatus(
            com._projects.registration.model.core.enums.ApplicationStatus.valueOf(status));
    }

    public List<CandidateApplication> getAll() {
        return applicationRepo.findAll();
    }

    public CandidateApplication getById(Long id) {
        return applicationRepo.findById(id).orElse(null);
    }
} 