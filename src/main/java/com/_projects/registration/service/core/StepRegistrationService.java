package com._projects.registration.service.core;

import com._projects.registration.dto.core.RegistrationFormDTO;
import com._projects.registration.model.core.StepRegistration;
import com._projects.registration.model.core.enums.StepStatus;
import java.util.List;
import java.util.Map;

public interface StepRegistrationService {
    StepRegistration saveOrUpdateStep(Long userId, int stepNumber, Map<String, Object> data);
    StepRegistration getStepByUserAndNumber(Long userId, int stepNumber);
    boolean checkAllStepsValidated(Long userId);
    List<StepStatus> getProgress(Long userId);
    void saveCompleteForm(Long userId, RegistrationFormDTO form);
    boolean canModifyStep(Long userId, int stepNumber);
    StepRegistration updateStep(Long userId, int stepNumber, Map<String, Object> data);

    StepRegistration approveStep(Long userId, int stepNumber);
    StepRegistration rejectStep(Long userId, int stepNumber, String reason);
}
