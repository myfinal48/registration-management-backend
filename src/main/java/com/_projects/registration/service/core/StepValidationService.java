package com._projects.registration.service.core;

import com._projects.registration.model.core.Application;
import com._projects.registration.model.core.StepRegistration;
import com._projects.registration.model.core.enums.DocumentStatus;
import com._projects.registration.model.core.enums.StepStatus;
import com._projects.registration.repository.core.ApplicationRepository;
import com._projects.registration.repository.core.StepRegistrationRepository;
import com._projects.registration.repository.core.UploadedDocumentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class StepValidationService {
    
    private final StepRegistrationRepository stepRepo;
    private final ApplicationRepository applicationRepo;
    private final UploadedDocumentRepository documentRepo;

    /**
     * Automatically validate step 5 if all conditions are met
     */
    public void autoValidateStep5(Long userId) {
        java.util.List<Application> apps = applicationRepo.findAllByUserId(userId);
        Application application = apps.isEmpty() ? null : apps.get(0);
        
        if (application == null) {
            log.warn("No application found for user {}", userId);
            return;
        }

        List<com._projects.registration.model.core.UploadedDocument> documents = 
                documentRepo.findByApplicationId(application.getId());
        
        boolean allDocumentsUploaded = !documents.isEmpty();
        boolean allDocumentsValidated = documents.stream()
                .allMatch(doc -> doc.getStatus() == DocumentStatus.VALIDATED);
        
        var step5 = stepRepo.findByApplicationAndStepNumber(application, 5).orElse(null);
        boolean termsAccepted = step5 != null && step5.getData() != null && 
                step5.getData().contains("\"termsAccepted\":true");
        
        if (allDocumentsUploaded && allDocumentsValidated && termsAccepted) {
            if (step5 != null && step5.getStatus() != StepStatus.VALIDATED) {
                step5.setStatus(StepStatus.VALIDATED);
                step5.setLastModifiedDate(LocalDateTime.now());
                stepRepo.save(step5);
                log.info("Step 5 auto-validated for user {}", userId);
            }
        } else {
            if (step5 != null && step5.getStatus() == StepStatus.VALIDATED) {
                step5.setStatus(StepStatus.IN_PROGRESS);
                step5.setLastModifiedDate(LocalDateTime.now());
                stepRepo.save(step5);
                log.info("Step 5 set to IN_PROGRESS for user {} - conditions not met", userId);
            }
        }
    }

    /**
     * Check if all steps are ready for submission
     */
    public boolean isReadyForSubmission(Long userId) {
        java.util.List<Application> apps = applicationRepo.findAllByUserId(userId);
        Application application = apps.isEmpty() ? null : apps.get(0);
        
        if (application == null) {
            return false;
        }

        List<StepRegistration> steps = stepRepo.findByApplicationId(application.getId());
        boolean allStepsValidated = steps.stream()
                .filter(step -> step.getStepNumber() >= 1 && step.getStepNumber() <= 5)
                .allMatch(step -> step.getStatus() == StepStatus.VALIDATED);

        List<com._projects.registration.model.core.UploadedDocument> documents = 
                documentRepo.findByApplicationId(application.getId());
        boolean allDocumentsValidated = documents.stream()
                .allMatch(doc -> doc.getStatus() == DocumentStatus.VALIDATED);
        return allStepsValidated && allDocumentsValidated;
    }
} 