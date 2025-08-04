package com._projects.registration.repository.core;

import com._projects.registration.model.core.Application;
import com._projects.registration.model.core.enums.ApplicationStatus;
import com._projects.registration.model.security.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository for managing applications
 */
@Repository
public interface ApplicationRepository extends JpaRepository<Application, Long> {
    
    /**
     * Find all applications by user ID
     * @param userId ID of the user
     * @return List of applications
     */
    List<Application> findAllByUserId(Long userId);
    
    /**
     * Find applications by status
     * @param status Status to search for
     * @return List of applications with this status
     */
    List<Application> findByApplicationStatus(ApplicationStatus status);
    
    /**
     * Count the number of applications assigned to an agent
     * @param agent The agent
     * @return The number of applications assigned
     */
    long countByAssignedAgent(User agent);
    
    /**
     * Find an application by user ID and session ID
     * @param userId ID of the user
     * @param sessionId ID of the session
     * @return The application if found
     */
    Optional<Application> findByUserIdAndSessionId(Long userId, Long sessionId);
    
    /**
     * Find applications assigned to an agent
     * @param agent The agent
     * @return List of applications assigned
     */
    List<Application> findByAssignedAgent(User agent);
    
    /**
     * Find applications by status and assigned agent
     * @param status Status to search for
     * @param agent The agent
     * @return List of applications with this status and assigned to this agent
     */
    List<Application> findByApplicationStatusAndAssignedAgent(ApplicationStatus status, User agent);
    
    /**
     * Check if a user already has an application for a given session
     * @param userId ID of the user
     * @param sessionId ID of the session
     * @return true if an application exists
     */
    boolean existsByUserIdAndSessionId(Long userId, Long sessionId);
    
    /**
     * Find unassigned applications by status
     * @param status Status to search for
     * @return List of applications with this status and not assigned to an agent
     */
    @Query("SELECT ca FROM Application ca WHERE ca.applicationStatus = :status AND ca.assignedAgent IS NULL")
    List<Application> findUnassignedApplicationsByStatus(@Param("status") ApplicationStatus status);
}
