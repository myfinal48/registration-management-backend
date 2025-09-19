package com._projects.registration.service.core;

import com._projects.registration.dto.core.RegistrationFormDTO;
import com._projects.registration.dto.core.StepRegistrationDTO;
import com._projects.registration.dto.core.SubmissionStatusDTO;
import com._projects.registration.dto.core.Step1DTO;
import com._projects.registration.dto.core.Step2DTO;
import com._projects.registration.dto.core.Step3DTO;
import com._projects.registration.model.core.Application;
import com._projects.registration.model.core.StepRegistration;
import com._projects.registration.model.core.enums.StepStatus;
import com._projects.registration.model.security.User;

import java.util.List;
import java.util.Map;

import com._projects.registration.dto.core.ApplicationSubmissionResponseDTO;

public interface StepRegistrationService {
    StepRegistration saveOrUpdateStep(Long userId, int stepNumber, Map<String, Object> data, Long agentId);
    StepRegistration updateStep(Long userId, int stepNumber, Map<String, Object> data);
    
    StepRegistration saveOrUpdateStep1(Long userId, Step1DTO dto, Long agentId);
    StepRegistration saveOrUpdateStep2(Long userId, Step2DTO dto, Long agentId);
    StepRegistration saveOrUpdateStep3(Long userId, Step3DTO dto, Long agentId);
    
    
    StepRegistration getStepByUserAndNumber(Long userId, int stepNumber);
    boolean checkAllStepsValidated(Long userId);
    List<StepStatus> getProgress(Long userId);
    void saveCompleteForm(Long userId, RegistrationFormDTO form);
    boolean canModifyStep(Long userId, int stepNumber);
    boolean isReadyForSubmission(Long userId);

    ApplicationSubmissionResponseDTO submitApplication(Long userId);

    SubmissionStatusDTO getSubmissionStatus(Long userId);
    Application getApplicationByUserId(Long userId);
    
    double getProgressPercentage(Long userId);
    StepRegistration markStepAsInProgress(Long userId, int stepNumber);
    
    List<StepRegistrationDTO> getAllValidatedStepsByUserId(Long userId);

    StepRegistration validateOrRejectStep(Long stepId, StepStatus status, String comment, User agent);

    StepRegistration getStepById(Long stepId);
}
