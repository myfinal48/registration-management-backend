package com._projects.registration.service.core;

import com._projects.registration.model.core.CandidateApplication;
import com._projects.registration.model.core.StepRegistration;
import com._projects.registration.model.core.UploadedDocument;
import com._projects.registration.model.core.enums.DocumentStatus;
import com._projects.registration.model.core.enums.StepStatus;
import com._projects.registration.repository.core.CandidateApplicationRepository;
import com._projects.registration.repository.core.StepRegistrationRepository;
import com._projects.registration.repository.core.UploadedDocumentRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.IOException;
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
    private final ObjectMapper objectMapper;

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
        List<UploadedDocument> documents = documentRepo.findByApplicationUserId(userId);
        
        boolean allDocumentsUploaded = !documents.isEmpty();
        boolean allDocumentsValidated = areAllDocumentsValidated(documents);
        
        // Check if payment is completed
        boolean paymentCompleted = paymentService.isPaymentCompleted(userId);
        
        // Check if step 5 exists and terms are accepted
        var step5 = stepRepo.findByApplicationAndStepNumber(application, 5).orElse(null);
        boolean termsAccepted = checkTermsAccepted(step5, userId);
        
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
        List<UploadedDocument> documents = documentRepo.findByApplicationUserId(userId);
        boolean allDocumentsValidated = areAllDocumentsValidated(documents);

        // Check if payment is completed
        boolean paymentCompleted = paymentService.isPaymentCompleted(userId);

        return allStepsValidated && allDocumentsValidated && paymentCompleted;
    }

    /**
     * Check if all documents are validated
     */
    private boolean areAllDocumentsValidated(List<UploadedDocument> documents) {
        return documents.stream()
                .allMatch(doc -> doc.getStatus() == DocumentStatus.VALIDE);
    }

    /**
     * Check if terms are accepted in step 5 data
     */
    private boolean checkTermsAccepted(StepRegistration step5, Long userId) {
        if (step5 == null || step5.getData() == null) {
            return false;
        }
        
        try {
            JsonNode dataNode = objectMapper.readTree(step5.getData());
            return dataNode.path("termsAccepted").asBoolean(false);
        } catch (IOException e) {
            log.error("Failed to parse step5 data for user {}", userId, e);
            return false;
        }
    }
} 