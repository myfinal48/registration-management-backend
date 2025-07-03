package com._projects.registration.repository.core;

import com._projects.registration.model.core.CandidateApplication;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface CandidateApplicationRepository extends JpaRepository<CandidateApplication, Long> {
    Optional<CandidateApplication> findByUserId(Long userId);
}
