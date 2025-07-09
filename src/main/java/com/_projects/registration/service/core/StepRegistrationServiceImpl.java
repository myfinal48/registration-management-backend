package com._projects.registration.service.core;

import com._projects.registration.dto.core.RegistrationFormDTO;
import com._projects.registration.model.core.CandidateApplication;
import com._projects.registration.model.core.StepRegistration;
import com._projects.registration.model.core.enums.StepStatus;
import com._projects.registration.model.core.enums.ApplicationStatus;
import com._projects.registration.repository.core.CandidateApplicationRepository;
import com._projects.registration.repository.core.StepRegistrationRepository;
import com._projects.registration.repository.security.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import com._projects.registration.exceptions.StepRegistrationException;
import com._projects.registration.exceptions.StepModificationNotAllowedException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class StepRegistrationServiceImpl implements StepRegistrationService {
    private static final Logger logger = LoggerFactory.getLogger(StepRegistrationServiceImpl.class);
    private final StepRegistrationRepository stepRepo;
    private final CandidateApplicationRepository applicationRepo;
    private final UserRepository userRepo;
    private final ObjectMapper objectMapper;

    @Override
    public StepRegistration saveOrUpdateStep(Long userId, int stepNumber, Map<String, Object> data) {
        if (!canModifyStep(userId, stepNumber)) {
            throw new StepModificationNotAllowedException(
                "Step " + stepNumber + " cannot be updated because it is already validated/rejected or the application is approved/submitted");
        }
        CandidateApplication application;
        if (stepNumber == 1) {
            application = applicationRepo.findByUserId(userId)
                .orElseGet(() -> {
                    logger.info("Creating new CandidateApplication for userId: {}", userId);
                    var user = userRepo.findById(userId)
                        .orElseThrow(() -> {
                            logger.error("User not found for id: {}", userId);
                            return new StepRegistrationException("User not found for id: " + userId, null);
                        });
                    CandidateApplication newApp = new CandidateApplication();
                    newApp.setUser(user);
                    return applicationRepo.save(newApp);
                });
        } else {
            application = applicationRepo.findByUserId(userId).orElseThrow();
        }
        StepRegistration step = stepRepo.findByApplicationAndStepNumber(application, stepNumber)
                .orElse(new StepRegistration(stepNumber, application));
        step.setStatus(StepStatus.IN_PROGRESS);
        step.setLastModifiedDate(LocalDateTime.now());
        try {
            step.setData(objectMapper.writeValueAsString(data));
        } catch (JsonProcessingException e) {
            throw new StepRegistrationException("JSON serialization error", e);
        }
        return stepRepo.save(step);
    }

    @Override
    public StepRegistration getStepByUserAndNumber(Long userId, int stepNumber) {
        CandidateApplication application = getOrCreateApplication(userId, false);
        return stepRepo.findByApplicationAndStepNumber(application, stepNumber).orElse(null);
    }

    @Override
    public boolean checkAllStepsValidated(Long userId) {
        CandidateApplication application = getOrCreateApplication(userId, false);
        List<StepRegistration> steps = stepRepo.findByApplicationId(application.getId());
        return steps.stream().allMatch(e -> e.getStatus() == StepStatus.VALIDATED);
    }

    @Override
    public List<StepStatus> getProgress(Long userId) {
        CandidateApplication application = getOrCreateApplication(userId, false);
        List<StepRegistration> steps = stepRepo.findByApplicationId(application.getId());
        return steps.stream().map(StepRegistration::getStatus).toList();
    }

    @Override
    public void saveCompleteForm(Long userId, RegistrationFormDTO form) {
        saveOrUpdateStep(userId, 1, objectMapper.convertValue(form.getPersonalInfo(), Map.class));
        saveOrUpdateStep(userId, 3, objectMapper.convertValue(form.getEducation(), Map.class));
    }

    @Override
    public boolean canModifyStep(Long userId, int stepNumber) {
        CandidateApplication application = applicationRepo.findByUserId(userId).orElse(null);

        if (application == null) return stepNumber == 1;

        if (application.getApplicationStatus() == ApplicationStatus.APPROVED ||
                application.getApplicationStatus() == ApplicationStatus.SUBMITTED) {
            return false;
        }

        StepRegistration step = stepRepo.findByApplicationAndStepNumber(application, stepNumber).orElse(null);
        return step == null || (step.getStatus() != StepStatus.VALIDATED && step.getStatus() != StepStatus.REJECTED);
    }

    @Override
    public StepRegistration updateStep(Long userId, int stepNumber, Map<String, Object> data) {
        if (!canModifyStep(userId, stepNumber)) {
            throw new StepModificationNotAllowedException(
                "Step " + stepNumber + " cannot be updated because it is already validated/rejected or the application is approved/submitted");
        }
        CandidateApplication application = applicationRepo.findByUserId(userId).orElseThrow();
        StepRegistration step = stepRepo.findByApplicationAndStepNumber(application, stepNumber)
                .orElseThrow(() -> new StepRegistrationException("Step not found", null));
        step.setLastModifiedDate(LocalDateTime.now());
        try {
            step.setData(objectMapper.writeValueAsString(data));
        } catch (JsonProcessingException e) {
            throw new StepRegistrationException("JSON serialization error", e);
        }
        return stepRepo.save(step);
    }

    @Override
    public StepRegistration approveStep(Long userId, int stepNumber) {
        CandidateApplication application = applicationRepo.findByUserId(userId).orElseThrow();
        StepRegistration step = stepRepo.findByApplicationAndStepNumber(application, stepNumber)
                .orElseThrow(() -> new StepRegistrationException("Step not found", null));
        step.setStatus(StepStatus.VALIDATED);
        step.setLastModifiedDate(LocalDateTime.now());
        return stepRepo.save(step);
    }

    @Override
    public StepRegistration rejectStep(Long userId, int stepNumber, String reason) {
        CandidateApplication application = applicationRepo.findByUserId(userId).orElseThrow();
        StepRegistration step = stepRepo.findByApplicationAndStepNumber(application, stepNumber)
                .orElseThrow(() -> new StepRegistrationException("Step not found", null));
        step.setStatus(StepStatus.REJECTED);
        step.setLastModifiedDate(LocalDateTime.now());
        // Ajout de la raison dans les données de l'étape (optionnel)
        try {
            Map<String, Object> data = objectMapper.readValue(step.getData(), Map.class);
            data.put("rejectionReason", reason);
            step.setData(objectMapper.writeValueAsString(data));
        } catch (Exception e) {
            // Si erreur, on ignore la raison mais on rejette quand même
        }
        return stepRepo.save(step);
    }

    private CandidateApplication getOrCreateApplication(Long userId, boolean createIfAbsent) {
        return applicationRepo.findByUserId(userId).orElseGet(() -> {
            if (!createIfAbsent) throw new StepRegistrationException("Candidate application not found for userId: " + userId, null);
            logger.info("Creating new CandidateApplication for userId: {}", userId);
            var user = userRepo.findById(userId)
                    .orElseThrow(() -> new StepRegistrationException("User not found for id: " + userId, null));
            CandidateApplication app = new CandidateApplication();
            app.setUser(user);
            return applicationRepo.save(app);
        });
    }
}
