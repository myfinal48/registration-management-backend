package com._projects.registration.service.core;

import com._projects.registration.dto.core.ApplicationResponseDTO;
import com._projects.registration.dto.core.ApplicationDetailsDTO;
import com._projects.registration.model.core.Application;
import com._projects.registration.model.core.enums.ApplicationStatus;

import java.util.List;

/**
 * Interface for application service
 */
public interface ApplicationService {

    /**
     * Submit an application
     * @param userId ID of the user
     * @throws com._projects.registration.exceptions.ApiException if the application is not ready or already submitted
     */
    void submitApplication(Long userId);

    /**
     * Submit an application with selection of majors
     * @param applicationId ID of the application
     * @param primaryMajorId ID of the primary major
     * @param secondaryMajorId ID of the secondary major (optional)
     * @throws com._projects.registration.exceptions.ApiException if the application is not ready or already submitted
     */
    void submitApplication(Long applicationId, Long primaryMajorId, Long secondaryMajorId);

    /**
     * Check if an application is ready for submission
     * @param userId ID of the user
     * @return true if the application is ready
     */
    boolean isReadyForSubmission(Long userId);

    /**
     * Reset an application to IN_PROGRESS status (admin only)
     * @param userId ID of the user
     */
    void revertToInProgress(Long userId);

    /**
     * Reset all steps of an application to IN_PROGRESS (admin only)
     * @param userId ID of the user
     */
    void resetAllStepsToInProgress(Long userId);

    /**
     * Get all applications by status
     * @param status Status to filter
     * @return List of applications
     */
    List<ApplicationResponseDTO> getAllByStatus(ApplicationStatus status);

    /**
     * Get all applications by status, optionally including step details.
     * @param status Status to filter.
     * @param includeSteps Whether to include step details.
     * @return List of applications.
     */
    List<ApplicationResponseDTO> getAllByStatus(ApplicationStatus status, boolean includeSteps);

    /**
     * Get all applications
     * @return List of applications
     */
    List<ApplicationResponseDTO> getAll();

    /**
     * Get all applications, optionally including step details.
     * @param includeSteps Whether to include step details.
     * @return List of applications.
     */
    List<ApplicationResponseDTO> getAll(boolean includeSteps);


    /**
     * Get an application by its ID
     * @param id ID of the application
     * @return The application or null if not found
     */
    ApplicationResponseDTO getById(Long id);

    /**
     * Get an application by its ID, optionally including step details.
     * @param id ID of the application
     * @param includeSteps Whether to include step details.
     * @return The application or null if not found
     */
    ApplicationResponseDTO getById(Long id, boolean includeSteps);

    /**
     * Get applications by candidate
     * @param userId ID of the candidate
     * @return List of applications
     */
    List<ApplicationResponseDTO> getApplicationsByCandidate(Long userId);

    /**
     * Get applications by agent
     * @param agentId ID of the agent
     * @return List of applications
     */
    List<ApplicationResponseDTO> getApplicationsByAgent(Long agentId);

    /**
     * Assign an agent to an application
     * @param applicationId ID of the application
     * @param agentId ID of the agent
     */
    void assignAgentToApplication(Long applicationId, Long agentId);

    /**
     * Reassign an agent to an application
     * @param applicationId ID of the application
     * @param newAgentId ID of the new agent
     */
    void reassignAgentToApplication(Long applicationId, Long newAgentId);

    /**
     * Create and submit a new application
     * @param userId ID of the user
     * @param sessionId ID of the session
     * @return The created application
     */
    ApplicationResponseDTO createApplication(Long userId, Long sessionId);


    /**
     * Save an application
     * @param application The application to save
     * @return The saved application
     */
    Application save(Application application);

    /**
     * Get an application by user and session
     * @param userId ID of the user
     * @param sessionId ID of the session
     * @return The application or null if not found
     */
    ApplicationResponseDTO getApplicationByUserAndSession(Long userId, Long sessionId);

    /**
     * Get the first application of a user (entity)
     * @param userId ID of the user
     * @return The first application or null
     */
    Application getFirstApplicationEntityByUserId(Long userId);

    /**
     * Delete an application by its ID
     * @param id ID of the application to delete
     */
    void deleteById(Long id);

    /**
     * Validate or reject an application (passage au statut APPROVED ou REJECTED)
     * @param applicationId ID of the application
     * @param agentId ID of the agent who performs the action
     * @param status The new status (APPROVED or REJECTED)
     * @param comment A comment (required if rejected)
     */
    void validateOrRejectApplication(Long applicationId, Long agentId, ApplicationStatus status, String comment);

    /**
     * Mark an application as paid (passage au statut PAID)
     * @param applicationId ID of the application
     */
    void markAsPaid(Long applicationId);

    /**
     * Get complete application details including user, steps, documents, and majors
     * @param applicationId ID of the application
     * @return Complete application details or null if not found
     */
    ApplicationDetailsDTO getApplicationDetails(Long applicationId);
}