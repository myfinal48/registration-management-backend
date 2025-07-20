package com._projects.registration.service.core;

import com._projects.registration.dto.core.RegistrationFormDTO;
import com._projects.registration.dto.core.SubmissionStatusDTO;
import com._projects.registration.model.core.StepRegistration;
import com._projects.registration.model.core.enums.StepStatus;
import java.util.List;
import java.util.Map;
import com._projects.registration.model.core.CandidateApplication;
import com._projects.registration.dto.core.ApplicationSubmissionResponseDTO;

public interface StepRegistrationService {
    StepRegistration saveOrUpdateStep(Long userId, int stepNumber, Map<String, Object> data, Long agentId);
    StepRegistration getStepByUserAndNumber(Long userId, int stepNumber);
    boolean checkAllStepsValidated(Long userId);
    List<StepStatus> getProgress(Long userId);
    void saveCompleteForm(Long userId, RegistrationFormDTO form);
    boolean canModifyStep(Long userId, int stepNumber);
    StepRegistration updateStep(Long userId, int stepNumber, Map<String, Object> data);
    boolean isReadyForSubmission(Long userId);

    ApplicationSubmissionResponseDTO submitApplication(Long userId);

    SubmissionStatusDTO getSubmissionStatus(Long userId);
    CandidateApplication getApplicationByUserId(Long userId);
    
    /**
     * Calcule le pourcentage de progression basé sur les 5 étapes
     * (3 étapes normales + upload documents + choix filière)
     */
    double getProgressPercentage(Long userId);
    void markStepAsValidated(Long userId, int stepNumber);
}
