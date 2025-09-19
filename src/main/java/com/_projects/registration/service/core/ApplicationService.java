package com._projects.registration.service.core;

import com._projects.registration.dto.core.ApplicationResponseDTO;
import com._projects.registration.dto.core.ApplicationDetailsDTO;
import com._projects.registration.model.core.Application;
import com._projects.registration.model.core.enums.ApplicationStatus;

import java.util.List;

public interface ApplicationService {

    void submitApplication(Long userId);

    void submitApplication(Long applicationId, Long primaryMajorId, Long secondaryMajorId);

    boolean isReadyForSubmission(Long userId);

    void revertToInProgress(Long userId);

    void resetAllStepsToInProgress(Long userId);

    List<ApplicationResponseDTO> getAllByStatus(ApplicationStatus status);

    List<ApplicationResponseDTO> getAllByStatus(ApplicationStatus status, boolean includeSteps);

    List<ApplicationResponseDTO> getAll();

    List<ApplicationResponseDTO> getAll(boolean includeSteps);

    ApplicationResponseDTO getById(Long id);

    ApplicationResponseDTO getById(Long id, boolean includeSteps);

    List<ApplicationResponseDTO> getApplicationsByCandidate(Long userId);

    List<ApplicationResponseDTO> getApplicationsByAgent(Long agentId);

    void assignAgentToApplication(Long applicationId, Long agentId);

    void reassignAgentToApplication(Long applicationId, Long newAgentId);

    ApplicationResponseDTO createApplication(Long userId, Long sessionId);

    Application save(Application application);

    ApplicationResponseDTO getApplicationByUserAndSession(Long userId, Long sessionId);

    Application getFirstApplicationEntityByUserId(Long userId);

    void deleteById(Long id);

    void validateOrRejectApplication(Long applicationId, Long agentId, ApplicationStatus status, String comment);

    void markAsPaid(Long applicationId);

    ApplicationDetailsDTO getApplicationDetails(Long applicationId);
}