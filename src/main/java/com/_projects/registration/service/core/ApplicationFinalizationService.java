package com._projects.registration.service.core;

import com._projects.registration.model.core.CandidateApplication;
import com._projects.registration.model.core.StepRegistration;
import com._projects.registration.model.core.UploadedDocument;
import com._projects.registration.model.core.Session;
import com._projects.registration.model.core.Major;
import com._projects.registration.model.security.User;
import com._projects.registration.model.core.enums.ApplicationStatus;
import com._projects.registration.model.core.enums.DocumentStatus;
import com._projects.registration.model.core.enums.StepStatus;
import com._projects.registration.repository.core.CandidateApplicationRepository;
import com._projects.registration.repository.core.StepRegistrationRepository;
import com._projects.registration.repository.core.UploadedDocumentRepository;
import com._projects.registration.repository.core.SessionRepository;
import com._projects.registration.repository.core.MajorRepository;
import com._projects.registration.repository.security.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import com._projects.registration.exceptions.ApiException;
import org.springframework.http.HttpStatus;
import com._projects.registration.service.email.EmailService;
import com._projects.registration.service.core.StepRegistrationService;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Random;

@Service
@RequiredArgsConstructor
@Slf4j
public class ApplicationFinalizationService {
    private final CandidateApplicationRepository applicationRepo;
    private final StepRegistrationRepository stepRepo;
    private final UploadedDocumentRepository documentRepo;
    private final SessionRepository sessionRepo;
    private final UserRepository userRepo;
    private final MajorRepository majorRepo;
    private final EmailService emailService;
    private final StepRegistrationService stepRegistrationService;

    public void submitApplication(Long userId) {
        var apps = applicationRepo.findAllByUserId(userId);
        if (apps.isEmpty()) {
            throw new ApiException("Candidate not found", HttpStatus.NOT_FOUND, null);
        }
        CandidateApplication app = apps.get(0);
        if (app.getApplicationStatus() == ApplicationStatus.SUBMITTED) {
            throw new ApiException("The application has already been submitted.", HttpStatus.CONFLICT, null);
        }
        if (!isReadyForSubmissionAdmin(app)) {
            throw new ApiException("Application not ready for submission. Ensure all steps are completed, all documents are uploaded, and a major is selected.", HttpStatus.BAD_REQUEST, null);
        }
        app.setApplicationStatus(ApplicationStatus.SUBMITTED);
        app.setSubmissionDate(LocalDateTime.now());
        applicationRepo.save(app);
        // Auto-assign an agent to the application
        try {
            autoAssignAgent(app.getId());
            log.info("Agent auto-assigned to application {} for userId {}", app.getId(), userId);
        } catch (Exception e) {
            log.warn("Failed to auto-assign agent to application {}: {}", app.getId(), e.getMessage());
        }
        log.info("Application submitted for userId {}", userId);
        // Envoi d'un email à l'agent assigné à la candidature
        if (app.getAssignedAgent() != null && app.getAssignedAgent().getEmail() != null) {
            String subject = "Nouvelle candidature soumise";
            String body = "Un candidat vient de soumettre sa candidature. Veuillez la traiter.";
            try {
                emailService.sendEmail(app.getAssignedAgent().getEmail(), subject, body);
            } catch (Exception e) {
                log.error("Erreur lors de l'envoi de l'email à l'agent ({}): {}", app.getAssignedAgent().getEmail(), e.getMessage());
                // Optionnel : notifier un admin, loguer pour retry, etc.
            }
        }
    }

    /**
     * Vérifie que toutes les étapes sont remplies (IN_PROGRESS ou VALIDATED),
     * tous les documents sont uploadés, et la filière est choisie (logique harmonisée avec le candidat/agent)
     */
    private boolean isReadyForSubmissionAdmin(CandidateApplication app) {
        if (app == null) return false;
        // Toutes les étapes doivent être IN_PROGRESS ou VALIDATED
        List<StepRegistration> steps = stepRepo.findByApplicationId(app.getId());
        boolean allStepsCompleted = steps.stream()
                .allMatch(step -> step.getStatus() == StepStatus.IN_PROGRESS || step.getStatus() == StepStatus.VALIDATED);
        // Tous les types de documents doivent être uploadés
        List<UploadedDocument> docs = documentRepo.findByApplicationId(app.getId());
        boolean allDocsUploaded = java.util.Arrays.stream(com._projects.registration.model.core.enums.DocumentType.values())
                .allMatch(type -> docs.stream().anyMatch(doc -> doc.getType() == type));
        // La filière doit être choisie
        boolean majorSelected = app.getPrimaryMajor() != null;
        return allStepsCompleted && allDocsUploaded && majorSelected;
    }

    public boolean isReadyForSubmission(Long userId) {
        return stepRegistrationService.isReadyForSubmission(userId);
    }
    // Optional: method to revert to IN_PROGRESS (admin)
    public void revertToInProgress(Long userId) {
        var apps = applicationRepo.findAllByUserId(userId);
        if (apps.isEmpty()) {
            throw new RuntimeException("Candidate not found");
        }
        CandidateApplication app = apps.get(0);
        app.setApplicationStatus(ApplicationStatus.IN_PROGRESS);
        applicationRepo.save(app);
        log.info("Application status reverted to IN_PROGRESS for userId {}", userId);
    }

    // Admin method to reset all steps to IN_PROGRESS for a candidate
    public void resetAllStepsToInProgress(Long userId) {
        var apps = applicationRepo.findAllByUserId(userId);
        if (apps.isEmpty()) {
            throw new RuntimeException("Candidate not found");
        }
        CandidateApplication app = apps.get(0);

        // Reset application status
        app.setApplicationStatus(ApplicationStatus.IN_PROGRESS);
        applicationRepo.save(app);

        // Reset all steps to IN_PROGRESS
        List<StepRegistration> steps = stepRepo.findByApplicationId(app.getId());
        for (StepRegistration step : steps) {
            step.setStatus(StepStatus.IN_PROGRESS);
            step.setLastModifiedDate(LocalDateTime.now());
        }
        stepRepo.saveAll(steps);

        log.info("All steps reset to IN_PROGRESS for userId {}", userId);
    }

    public List<CandidateApplication> getAllByStatus(String status) {
        return applicationRepo.findByApplicationStatus(
            com._projects.registration.model.core.enums.ApplicationStatus.valueOf(status));
    }

    public List<CandidateApplication> getAll() {
        return applicationRepo.findAll();
    }

    public CandidateApplication getById(Long id) {
        return applicationRepo.findById(id).orElse(null);
    }

    // Get applications for a specific candidate
    public List<CandidateApplication> getApplicationsByCandidate(Long userId) {
        return applicationRepo.findAllByUserId(userId);
    }

    // Get applications assigned to a specific agent
    public List<CandidateApplication> getApplicationsByAgent(Long agentId) {
        // TODO: Implement when agent assignment is added to the model
        // For now, return empty list
        return List.of();
    }

    // Assign an agent to an application
    public void assignAgentToApplication(Long applicationId, Long agentId) {
        CandidateApplication application = applicationRepo.findById(applicationId)
                .orElseThrow(() -> new ApiException("Application not found", HttpStatus.NOT_FOUND, null));
        
        User agent = userRepo.findById(agentId)
                .orElseThrow(() -> new ApiException("Agent not found", HttpStatus.NOT_FOUND, null));
        
        // Assign agent if the model supports it
        application.setAssignedAgent(agent);
        
        applicationRepo.save(application);
        log.info("Agent {} assigned to application {}", agentId, applicationId);
    }

    // Auto-assign a random agent to an application
    public void autoAssignAgent(Long applicationId) {
        List<User> agents = userRepo.findByRole(com._projects.registration.model.security.Role.AGENT);
        if (agents.isEmpty()) {
            throw new ApiException("No agents available for assignment", HttpStatus.BAD_REQUEST, null);
        }
        
        Random random = new Random();
        User randomAgent = agents.get(random.nextInt(agents.size()));
        
        assignAgentToApplication(applicationId, randomAgent.getId());
        log.info("Auto-assigned agent {} to application {}", randomAgent.getId(), applicationId);
    }

    // Create and submit a new application for a candidate (fusion création + soumission)
    public CandidateApplication createAndSubmitApplication(Long userId, Long sessionId, Long majorId, List<Long> stepIds) {
        User user = userRepo.findById(userId)
                .orElseThrow(() -> new ApiException("User not found", HttpStatus.NOT_FOUND, null));
        Session session = sessionRepo.findById(sessionId)
                .orElseThrow(() -> new ApiException("Session not found", HttpStatus.NOT_FOUND, null));
        if (!applicationRepo.findAllByUserId(userId).isEmpty()) {
            throw new ApiException("User already has an application", HttpStatus.CONFLICT, null);
        }
        CandidateApplication application = new CandidateApplication();
        application.setUser(user);
        application.setApplicationStatus(ApplicationStatus.SUBMITTED);
        application.setSession(session);
        application.setSubmissionDate(LocalDateTime.now());
        if (majorId != null) {
            Major major = majorRepo.findById(majorId).orElseThrow(() -> new ApiException("Major not found", HttpStatus.NOT_FOUND, null));
            application.setPrimaryMajor(major);
        }
        CandidateApplication savedApp = applicationRepo.save(application);
        if (stepIds != null && !stepIds.isEmpty()) {
            for (Long stepId : stepIds) {
                StepRegistration step = new StepRegistration();
                step.setApplication(savedApp);
                step.setStepNumber(stepId.intValue());
                step.setStatus(StepStatus.VALIDATED);
                step.setLastModifiedDate(LocalDateTime.now());
                stepRepo.save(step);
            }
        }
        try {
            assignAgentRoundRobin(savedApp.getId());
            log.info("Agent auto-assigned to application {} for userId {}", savedApp.getId(), userId);
        } catch (Exception e) {
            log.warn("Failed to auto-assign agent to application {}: {}", savedApp.getId(), e.getMessage());
        }
        log.info("Application created and submitted for userId {} (partial document submission allowed)", userId);
        return savedApp;
    }

    // Nouvelle méthode d'assignation d'agent (round-robin)
    private void assignAgentRoundRobin(Long applicationId) {
        List<User> agents = userRepo.findByRole(com._projects.registration.model.security.Role.AGENT);
        if (agents.isEmpty()) {
            throw new ApiException("No agents available for assignment", HttpStatus.BAD_REQUEST, null);
        }
        // Sélectionner l'agent avec le moins d'applications assignées
        User selectedAgent = agents.stream()
            .min((a, b) -> Long.compare(
                applicationRepo.countByAssignedAgent(a),
                applicationRepo.countByAssignedAgent(b)))
            .orElse(agents.get(0));
        assignAgentToApplication(applicationId, selectedAgent.getId());
        log.info("Round-robin assigned agent {} to application {}", selectedAgent.getId(), applicationId);
    }

    // Réattribution manuelle d'un agent à une candidature (admin)
    public void reassignAgentToApplication(Long applicationId, Long newAgentId) {
        CandidateApplication application = applicationRepo.findById(applicationId)
                .orElseThrow(() -> new ApiException("Application not found", HttpStatus.NOT_FOUND, null));
        User newAgent = userRepo.findById(newAgentId)
                .orElseThrow(() -> new ApiException("Agent not found", HttpStatus.NOT_FOUND, null));
        application.setAssignedAgent(newAgent);
        applicationRepo.save(application);
        log.info("Agent {} reassigned to application {}", newAgentId, applicationId);
    }

    public CandidateApplication save(CandidateApplication application) {
        return applicationRepo.save(application);
    }

    public CandidateApplication getApplicationByUserAndSession(Long userId, Long sessionId) {
        return applicationRepo.findByUserIdAndSessionId(userId, sessionId).orElse(null);
    }
} 