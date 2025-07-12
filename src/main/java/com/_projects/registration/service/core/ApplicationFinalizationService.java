package com._projects.registration.service.core;

import com._projects.registration.model.core.CandidateApplication;
import com._projects.registration.model.core.StepRegistration;
import com._projects.registration.model.core.UploadedDocument;
import com._projects.registration.model.core.Session;
import com._projects.registration.model.security.User;
import com._projects.registration.model.core.enums.ApplicationStatus;
import com._projects.registration.model.core.enums.DocumentStatus;
import com._projects.registration.model.core.enums.StepStatus;
import com._projects.registration.repository.core.CandidateApplicationRepository;
import com._projects.registration.repository.core.StepRegistrationRepository;
import com._projects.registration.repository.core.UploadedDocumentRepository;
import com._projects.registration.repository.core.SessionRepository;
import com._projects.registration.repository.security.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import com._projects.registration.exceptions.ApiException;
import org.springframework.http.HttpStatus;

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

    public void submitApplication(Long userId) {
        CandidateApplication app = applicationRepo.findByUserId(userId)
                .orElseThrow(() -> new ApiException("Candidate not found", HttpStatus.NOT_FOUND, null));
        if (app.getApplicationStatus() == ApplicationStatus.SUBMITTED) {
            throw new ApiException("The application has already been submitted.", HttpStatus.CONFLICT, null);
        }
        
        // Vérifier que toutes les étapes 1 à 5 sont remplies (présentes)
        List<StepRegistration> steps = stepRepo.findByApplicationId(app.getId());
        boolean allStepsFilled = steps.stream().filter(s -> s.getStepNumber() >= 1 && s.getStepNumber() <= 5)
            .allMatch(s -> s.getData() != null && !s.getData().isEmpty());
        
        // Vérifier que tous les documents demandés sont uploadés
        List<UploadedDocument> docs = documentRepo.findByApplicationUserId(userId);
        boolean hasCniRecto = docs.stream().anyMatch(d -> d.getType() == com._projects.registration.model.core.enums.DocumentType.CNI_RECTO);
        boolean hasCniVerso = docs.stream().anyMatch(d -> d.getType() == com._projects.registration.model.core.enums.DocumentType.CNI_VERSO);
        boolean hasActeNaissance = docs.stream().anyMatch(d -> d.getType() == com._projects.registration.model.core.enums.DocumentType.ACTE_NAISSANCE);
        boolean hasDiplomeBac = docs.stream().anyMatch(d -> d.getType() == com._projects.registration.model.core.enums.DocumentType.DIPLOME_BAC);
        boolean hasPhotoIdentite = docs.stream().anyMatch(d -> d.getType() == com._projects.registration.model.core.enums.DocumentType.PHOTO_IDENTITE);
        
        // Keep only the final validation check
        var step5 = stepRepo.findByApplicationAndStepNumber(app, 5).orElse(null);
        boolean step5Completed = step5 != null && step5.getStatus() == StepStatus.VALIDATED;

        if (!allStepsFilled || !(hasCniRecto && hasCniVerso && hasActeNaissance && hasDiplomeBac && hasPhotoIdentite) || !step5Completed) {
            throw new ApiException("Cannot submit: all steps must be validated, documents approved, and terms accepted", HttpStatus.BAD_REQUEST, null);
        }
        
        app.setApplicationStatus(ApplicationStatus.SUBMITTED);
        app.setSubmissionDate(LocalDateTime.now());
        applicationRepo.save(app);
        
        // Mettre à jour le statut de chaque étape et document à IN_PROGRESS (en attente de validation)
        for (StepRegistration step : steps) {
            step.setStatus(StepStatus.IN_PROGRESS);
            step.setLastModifiedDate(LocalDateTime.now());
        }
        stepRepo.saveAll(steps);
        for (UploadedDocument doc : docs) {
            doc.setStatus(DocumentStatus.EN_ATTENTE);
        }
        documentRepo.saveAll(docs);
        
        // Auto-assignation d'un agent (si besoin)
        try {
            autoAssignAgent(app.getId());
            log.info("Agent auto-assigned to application {} for userId {}", app.getId(), userId);
        } catch (Exception e) {
            log.warn("Failed to auto-assign agent to application {}: {}", app.getId(), e.getMessage());
        }
        log.info("Application submitted for userId {} (steps and documents now pending validation)", userId);
    }
    // Optional: method to revert to IN_PROGRESS (admin)
    public void revertToInProgress(Long userId) {
        CandidateApplication app = applicationRepo.findByUserId(userId)
                .orElseThrow(() -> new RuntimeException("Candidate not found"));
        app.setApplicationStatus(ApplicationStatus.IN_PROGRESS);
        applicationRepo.save(app);
        log.info("Application status reverted to IN_PROGRESS for userId {}", userId);
    }

    // Admin method to reset all steps to IN_PROGRESS for a candidate
    public void resetAllStepsToInProgress(Long userId) {
        CandidateApplication app = applicationRepo.findByUserId(userId)
                .orElseThrow(() -> new RuntimeException("Candidate not found"));

        // Reset application status
        app.setApplicationStatus(ApplicationStatus.IN_PROGRESS);
        applicationRepo.save(app);

        // Reset all steps to IN_PROGRESS
        List<StepRegistration> steps = stepRepo.findByApplicationId(app.getId());
        for (StepRegistration step : steps) {
            step.setStatus(StepStatus.IN_PROGRESS); // Utilisation d'un statut anglais existant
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

    // Create a new application for a candidate with session
    public CandidateApplication createApplication(Long userId, Long sessionId) {
        User user = userRepo.findById(userId)
                .orElseThrow(() -> new ApiException("User not found", HttpStatus.NOT_FOUND, null));
        
        Session session = sessionRepo.findById(sessionId)
                .orElseThrow(() -> new ApiException("Session not found", HttpStatus.NOT_FOUND, null));
        
        // Check if user already has an application
        if (applicationRepo.findByUserId(userId).isPresent()) {
            throw new ApiException("User already has an application", HttpStatus.CONFLICT, null);
        }
        
        CandidateApplication application = new CandidateApplication();
        application.setUser(user);
        application.setApplicationStatus(ApplicationStatus.IN_PROGRESS);
        application.setSession(session);
        
        
        CandidateApplication savedApp = applicationRepo.save(application);
        log.info("Application created for userId {} with sessionId {}", userId, sessionId);
        return savedApp;
    }

    // Get applications for a specific candidate
    public List<CandidateApplication> getApplicationsByCandidate(Long userId) {
        return applicationRepo.findByUserId(userId).stream().toList();
    }

    // Get applications assigned to a specific agent
    public List<CandidateApplication> getApplicationsByAgent(Long agentId) {
        // For now, return empty list
        return List.of();
    }

    // Assign an agent to an application
    public void assignAgentToApplication(Long applicationId, Long agentId) {
        CandidateApplication application = applicationRepo.findById(applicationId)
                .orElseThrow(() -> new ApiException("Application not found", HttpStatus.NOT_FOUND, null));
        
        User agent = userRepo.findById(agentId)
                .orElseThrow(() -> new ApiException("Agent not found", HttpStatus.NOT_FOUND, null));
        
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
} 