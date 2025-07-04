package com._projects.registration.repository.core;

import com._projects.registration.model.core.StepRegistration;
import com._projects.registration.model.core.CandidateApplication;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface StepRegistrationRepository extends JpaRepository<StepRegistration, Long> {
    Optional<StepRegistration> findByApplicationAndStepNumber(CandidateApplication application, int stepNumber);
    List<StepRegistration> findByApplicationId(Long applicationId);
}