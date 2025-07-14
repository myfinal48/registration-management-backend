package com._projects.registration.repository.core;

import com._projects.registration.model.core.CandidateApplication;
import com._projects.registration.model.security.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CandidateApplicationRepository extends JpaRepository<CandidateApplication, Long> {
    Optional<CandidateApplication> findByUserId(Long userId);
    java.util.List<CandidateApplication> findByApplicationStatus(com._projects.registration.model.core.enums.ApplicationStatus status);
    long countByAssignedAgent(User agent);
}
