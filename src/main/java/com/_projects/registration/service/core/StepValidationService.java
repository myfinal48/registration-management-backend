package com._projects.registration.service.core;

import com._projects.registration.model.core.CandidateApplication;
import com._projects.registration.model.core.StepRegistration;
import com._projects.registration.model.core.enums.DocumentStatus;
import com._projects.registration.model.core.enums.StepStatus;
import com._projects.registration.repository.core.CandidateApplicationRepository;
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
    private final CandidateApplicationRepository applicationRepo;
    private final UploadedDocumentRepository documentRepo;
    private final PaymentService paymentService;

    /**
     * Automatically validate step 5 if all conditions are met
     */
    public void autoValidateStep5(Long userId) {
        CandidateApplication application = applicationRepo.findByUserId(userId)
                .orElse(null);
        
        if (application == null) {
            log.warn("No application found for user {}", userId);
            return;
        }

        // Check if all documents are uploaded and validated
        List<com._projects.registration.model.core.UploadedDocument> documents = 
                documentRepo.findByApplicationUserId(userId);
        
        boolean allDocumentsUploaded = !documents.isEmpty();
        boolean allDocumentsValidated = documents.stream()
                .allMatch(doc -> doc.getStatus() == DocumentStatus.VALIDATED);
        
        // Check if payment is completed
        boolean paymentCompleted = paymentService.isPaymentCompleted(userId);
        
        // Check if step 5 exists and terms are accepted
        var step5 = stepRepo.findByApplicationAndStepNumber(application, 5).orElse(null);
        boolean termsAccepted = step5 != null && step5.getData() != null && 
                step5.getData().contains("\"termsAccepted\":true");
        
        // Auto-validate step 5 if all conditions are met
        if (allDocumentsUploaded && allDocumentsValidated && paymentCompleted && termsAccepted) {
            if (step5 != null && step5.getStatus() != StepStatus.VALIDATED) {
                step5.setStatus(StepStatus.VALIDATED);
                step5.setLastModifiedDate(LocalDateTime.now());
                stepRepo.save(step5);
                log.info("Step 5 auto-validated for user {}", userId);
            }
        } else {
            // If conditions are not met, set step 5 to IN_PROGRESS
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
        CandidateApplication application = applicationRepo.findByUserId(userId)
                .orElse(null);
        
        if (application == null) {
            return false;
        }

        // Check if all steps 1-5 are validated
        List<StepRegistration> steps = stepRepo.findByApplicationId(application.getId());
        boolean allStepsValidated = steps.stream()
                .filter(step -> step.getStepNumber() >= 1 && step.getStepNumber() <= 5)
                .allMatch(step -> step.getStatus() == StepStatus.VALIDATED);

        // Check if all documents are validated
        List<com._projects.registration.model.core.UploadedDocument> documents = 
                documentRepo.findByApplicationUserId(userId);
        boolean allDocumentsValidated = documents.stream()
                .allMatch(doc -> doc.getStatus() == DocumentStatus.VALIDATED);

        // Check if payment is completed
        boolean paymentCompleted = paymentService.isPaymentCompleted(userId);

        return allStepsValidated && allDocumentsValidated && paymentCompleted;
    }
} 