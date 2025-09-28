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

@Repository
public interface ApplicationRepository extends JpaRepository<Application, Long> {
    
    List<Application> findAllByUserId(Long userId);
    
    List<Application> findByApplicationStatus(ApplicationStatus status);
    
    long countByAssignedAgent(User agent);
    
    Optional<Application> findByUserIdAndSessionId(Long userId, Long sessionId);
    
    List<Application> findByAssignedAgent(User agent);
    
    List<Application> findByApplicationStatusAndAssignedAgent(ApplicationStatus status, User agent);
    
    boolean existsByUserIdAndSessionId(Long userId, Long sessionId);
    
    @Query("SELECT ca FROM Application ca WHERE ca.applicationStatus = :status AND ca.assignedAgent IS NULL")
    List<Application> findUnassignedApplicationsByStatus(@Param("status") ApplicationStatus status);
}
