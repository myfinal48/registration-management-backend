package com._projects.registration.service.core;

import com._projects.registration.dto.core.ApplicationResponseDTO;
import com._projects.registration.exceptions.ApiException;
import com._projects.registration.mapper.core.ApplicationMapper;
import com._projects.registration.model.core.Application;
import com._projects.registration.model.core.Major;
import com._projects.registration.model.core.Session;
import com._projects.registration.model.core.StepRegistration;
import com._projects.registration.model.core.UploadedDocument;
import com._projects.registration.model.core.enums.ApplicationStatus;
import com._projects.registration.model.core.enums.DocumentType;
import com._projects.registration.model.core.enums.StepStatus;
import com._projects.registration.model.security.Role;
import com._projects.registration.model.security.User;
import com._projects.registration.repository.core.ApplicationRepository;
import com._projects.registration.repository.core.MajorRepository;
import com._projects.registration.repository.core.SessionRepository;
import com._projects.registration.repository.core.StepRegistrationRepository;
import com._projects.registration.repository.core.UploadedDocumentRepository;
import com._projects.registration.repository.security.UserRepository;
import com._projects.registration.service.email.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

/**
 * Implémentation du service de gestion des candidatures
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class ApplicationServiceImpl implements ApplicationService {

    private final ApplicationRepository applicationRepo;
    private final StepRegistrationRepository stepRepo;
    private final UploadedDocumentRepository documentRepo;
    private final MajorRepository majorRepository;
    private final SessionRepository sessionRepository;
    private final UserRepository userRepo;
    private final EmailService emailService;
    private final ApplicationMapper applicationMapper;

    private static final String APPLICATION_NOT_FOUND = "Candidature non trouvée";

    @Override
    public void submitApplication(Long applicationId, Long primaryMajorId, Long secondaryMajorId) {
        log.info("Tentative de soumission de candidature {}", applicationId);

        Application application = applicationRepo.findById(applicationId)
                .orElseThrow(() -> new ApiException(APPLICATION_NOT_FOUND, HttpStatus.NOT_FOUND));

        if (application.getApplicationStatus() == ApplicationStatus.SUBMITTED) {
            throw new ApiException("Cette candidature a déjà été soumise", HttpStatus.CONFLICT);
        }

        if (primaryMajorId == null) {
            throw new ApiException("La filière principale est obligatoire.", HttpStatus.BAD_REQUEST);
        }

        Major primaryMajor = majorRepository.findById(primaryMajorId)
                .orElseThrow(() -> new ApiException("Filière principale non trouvée.", HttpStatus.NOT_FOUND));

        Major secondaryMajor = null;
        if (secondaryMajorId != null) {
            secondaryMajor = majorRepository.findById(secondaryMajorId)
                    .orElseThrow(() -> new ApiException("Filière secondaire non trouvée.", HttpStatus.NOT_FOUND));
        }

        application.setPrimaryMajor(primaryMajor);
        application.setSecondaryMajor(secondaryMajor);
        applicationRepo.save(application);

        if (!isReadyForSubmission(application)) {
            throw new ApiException(
                    "Candidature non prête pour la soumission. Veuillez compléter toutes les étapes, télécharger tous les documents requis et sélectionner une filière",
                    HttpStatus.BAD_REQUEST
            );
        }

        application.setApplicationStatus(ApplicationStatus.SUBMITTED);
        application.setSubmissionDate(LocalDateTime.now());
        applicationRepo.save(application);

        // Auto-assignation d'un agent
        try {
            autoAssignAgentRoundRobin(application.getId());
            log.info("Agent auto-assigné à la candidature{}", application.getId());
        } catch (Exception e) {
            log.warn("Échec de l'auto-assignation d'agent pour la candidature {}: {}", application.getId(), e.getMessage());
        }

        // Envoi d'email à l'agent assigné
        sendNotificationToAgent(application);

        log.info("Candidature soumise avec succès {}", applicationId);
    }

    @Override
    public boolean isReadyForSubmission(Application application) {

        // Vérification des étapes - on s'assure que les 3 étapes existent, peu importe leur statut.
        List<StepRegistration> steps = stepRepo.findByApplicationId(application.getId());
        boolean allStepsExist = steps.size() >= 3; // On vérifie qu'il y a au moins 3 étapes.

        // Vérification des documents - tous les types requis doivent être uploadés (DIPLOM_SUP est optionnel)
        List<UploadedDocument> documents = documentRepo.findByApplicationId(application.getId());
        boolean allDocsUploaded = Arrays.stream(DocumentType.values())
                .filter(type -> type != DocumentType.DIPLOME_SUP)
                .allMatch(type -> documents.stream().anyMatch(doc -> doc.getType() == type));

        // Vérification de la filière principale
        boolean majorSelected = application.getPrimaryMajor() != null;

        return allStepsExist && allDocsUploaded && majorSelected;
    }

    @Override
    public java.util.Map<String, Object> getSubmissionReadinessDetails(Long userId) {
        Application application = getFirstApplicationEntityByUserId(userId);
        if (application == null) {
            return java.util.Map.of(
                "error", "Application non trouvée pour l'utilisateur " + userId
            );
        }

        // Vérification des étapes
        List<StepRegistration> steps = stepRepo.findByApplicationId(application.getId());
        boolean allStepsCompleted = steps.stream()
                .allMatch(step -> step.getStatus() == StepStatus.IN_PROGRESS || step.getStatus() == StepStatus.VALIDATED);

        // Vérification des documents (DIPLOM_SUP est optionnel)
        List<UploadedDocument> documents = documentRepo.findByApplicationId(application.getId());
        boolean allDocsUploaded = Arrays.stream(DocumentType.values())
                .filter(type -> type != DocumentType.DIPLOME_SUP) // On exclut le DIPLOM_SUP des documents obligatoires
                .allMatch(type -> {
                    boolean found = documents.stream().anyMatch(doc -> doc.getType() == type);
                    if (!found) {
                        log.warn("    - Document obligatoire manquant pour le type: {}", type);
                    }
                    return found;
                });
        log.info("  - Condition des documents (DIPLOM_SUP optionnel): {}", allDocsUploaded);

        // Vérification de la filière
        boolean majorSelected = application.getPrimaryMajor() != null;

        // Détails des étapes
        java.util.List<java.util.Map<String, Object>> stepDetails = steps.stream()
                .map(step -> {
                    java.util.Map<String, Object> detail = new java.util.HashMap<>();
                    detail.put("stepNumber", step.getStepNumber());
                    detail.put("status", step.getStatus().toString());
                    return detail;
                })
                .collect(java.util.stream.Collectors.toList());

        // Détails des documents
        java.util.List<String> uploadedDocTypes = documents.stream()
                .map(doc -> doc.getType().toString())
                .collect(java.util.stream.Collectors.toList());

        java.util.List<String> requiredDocTypes = Arrays.stream(DocumentType.values())
                .map(Enum::toString)
                .collect(java.util.stream.Collectors.toList());

        return java.util.Map.of(
            "applicationId", application.getId(),
            "userId", userId,
            "isReady", allStepsCompleted && allDocsUploaded && majorSelected,
            "conditions", java.util.Map.of(
                "allStepsCompleted", allStepsCompleted,
                "allDocsUploaded", allDocsUploaded,
                "majorSelected", majorSelected
            ),
            "details", java.util.Map.of(
                "steps", stepDetails,
                "uploadedDocuments", uploadedDocTypes,
                "requiredDocuments", requiredDocTypes,
                "primaryMajor", application.getPrimaryMajor() != null ? application.getPrimaryMajor().getName() : null,
                "secondaryMajor", application.getSecondaryMajor() != null ? application.getSecondaryMajor().getName() : null
            )
        );
    }

    @Override
    public void deleteById(Long id) {
        log.info("Suppression de la candidature {}", id);

        if (!applicationRepo.existsById(id)) {
            throw new ApiException(APPLICATION_NOT_FOUND, HttpStatus.NOT_FOUND);
        }

        applicationRepo.deleteById(id);
        log.info("Candidature {} supprimée avec succès", id);
    }

    @Override
    public ApplicationResponseDTO getApplicationByUserAndSession(Long userId, Long sessionId) {
        return applicationRepo.findByUserIdAndSessionId(userId, sessionId)
                .map(applicationMapper::toResponseDTO)
                .orElse(null);
    }

    @Override
    public void revertToInProgress(Long userId) {
        log.info("Remise au statut IN_PROGRESS pour l'utilisateur {}", userId);

        Application application = getFirstApplicationEntityByUserId(userId);
        application.setApplicationStatus(ApplicationStatus.IN_PROGRESS);
        applicationRepo.save(application);

        log.info("Statut de candidature remis à IN_PROGRESS pour l'utilisateur {}", userId);
    }

    @Override
    public void resetAllStepsToInProgress(Long userId) {
        log.info("Réinitialisation de toutes les étapes pour l'utilisateur {}", userId);

        Application application = getFirstApplicationEntityByUserId(userId);

        // Remise du statut de candidature à IN_PROGRESS
        application.setApplicationStatus(ApplicationStatus.IN_PROGRESS);
        applicationRepo.save(application);

        // Remise de toutes les étapes à IN_PROGRESS
        List<StepRegistration> steps = stepRepo.findByApplicationId(application.getId());
        steps.forEach(step -> {
            step.setStatus(StepStatus.IN_PROGRESS);
            step.setLastModifiedDate(LocalDateTime.now());
        });
        stepRepo.saveAll(steps);

        log.info("Toutes les étapes réinitialisées à IN_PROGRESS pour l'utilisateur {}", userId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ApplicationResponseDTO> getAllByStatus(ApplicationStatus status) {
        List<Application> applications = applicationRepo.findByApplicationStatus(status);
        return applicationMapper.toResponseDTOList(applications);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ApplicationResponseDTO> getAll() {
        List<Application> applications = applicationRepo.findAll();
        return applicationMapper.toResponseDTOList(applications);
    }

    @Override
    @Transactional(readOnly = true)
    public ApplicationResponseDTO getById(Long id) {
        return applicationRepo.findById(id)
                .map(applicationMapper::toResponseDTO)
                .orElse(null);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ApplicationResponseDTO> getApplicationsByCandidate(Long userId) {
        List<Application> applications = applicationRepo.findAllByUserId(userId);
        return applicationMapper.toResponseDTOList(applications);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ApplicationResponseDTO> getApplicationsByAgent(Long agentId) {
        User agent = userRepo.findById(agentId)
                .orElseThrow(() -> new ApiException("Agent non trouvé", HttpStatus.NOT_FOUND));

        List<Application> applications = applicationRepo.findByAssignedAgent(agent);
        return applicationMapper.toResponseDTOList(applications);
    }

    @Override
    public void assignAgentToApplication(Long applicationId, Long agentId) {
        log.info("Assignation de l'agent {} à la candidature {}", agentId, applicationId);

        Application application = applicationRepo.findById(applicationId)
                .orElseThrow(() -> new ApiException(APPLICATION_NOT_FOUND, HttpStatus.NOT_FOUND));

        User agent = userRepo.findById(agentId)
                .orElseThrow(() -> new ApiException("Agent non trouvé", HttpStatus.NOT_FOUND));

        if (agent.getRole() != Role.AGENT && agent.getRole() != Role.ADMIN) {
            throw new ApiException("L'utilisateur spécifié n'est pas un agent", HttpStatus.BAD_REQUEST);
        }

        application.setAssignedAgent(agent);
        applicationRepo.save(application);

        log.info("Agent {} assigné avec succès à la candidature {}", agentId, applicationId);
    }

    @Override
    public void reassignAgentToApplication(Long applicationId, Long newAgentId) {
        log.info("Réassignation de l'agent {} à la candidature {}", newAgentId, applicationId);

        Application application = applicationRepo.findById(applicationId)
                .orElseThrow(() -> new ApiException(APPLICATION_NOT_FOUND, HttpStatus.NOT_FOUND));

        User newAgent = userRepo.findById(newAgentId)
                .orElseThrow(() -> new ApiException("Nouvel agent non trouvé", HttpStatus.NOT_FOUND));

        if (newAgent.getRole() != Role.AGENT && newAgent.getRole() != Role.ADMIN) {
            throw new ApiException("L'utilisateur spécifié n'est pas un agent", HttpStatus.BAD_REQUEST);
        }

        application.setAssignedAgent(newAgent);
        applicationRepo.save(application);

        log.info("Agent {} réassigné avec succès à la candidature {}", newAgentId, applicationId);
    }

    @Override
    public void validateApplication(Long applicationId, Long agentId) {
        log.info("Validation de la candidature {} par l'agent {}", applicationId, agentId);
        Application application = applicationRepo.findById(applicationId)
                .orElseThrow(() -> new ApiException(APPLICATION_NOT_FOUND, HttpStatus.NOT_FOUND));
        application.setApplicationStatus(ApplicationStatus.APPROVED);
        applicationRepo.save(application);
        sendValidationNotificationToCandidate(application);
    }

    @Override
    public void rejectApplication(Long applicationId, Long agentId, String reason) {
        log.info("Rejet de la candidature {} par l'agent {}", applicationId, agentId);
        Application application = applicationRepo.findById(applicationId)
                .orElseThrow(() -> new ApiException(APPLICATION_NOT_FOUND, HttpStatus.NOT_FOUND));
        application.setApplicationStatus(ApplicationStatus.REJECTED);
        applicationRepo.save(application);
        sendRejectionNotificationToCandidate(application, reason);
    }

    @Override
    public void markAsPaid(Long applicationId) {
        log.info("Marquage comme payée de la candidature {}", applicationId);
        Application application = applicationRepo.findById(applicationId)
                .orElseThrow(() -> new ApiException(APPLICATION_NOT_FOUND, HttpStatus.NOT_FOUND));
        application.setApplicationStatus(ApplicationStatus.PAID);
        applicationRepo.save(application);
    }

    @Override
    public ApplicationResponseDTO createApplication(Long userId, Long sessionId) {
        log.info("Création et soumission d'une nouvelle candidature pour l'utilisateur {} et la session {}", userId, sessionId);

        User user = userRepo.findById(userId)
                .orElseThrow(() -> new ApiException("Utilisateur non trouvé", HttpStatus.NOT_FOUND));

        Session session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ApiException("Session non trouvée", HttpStatus.NOT_FOUND));

        // Vérifier qu'il n'y a pas déjà une candidature pour cet utilisateur
        if (!applicationRepo.findAllByUserId(userId).isEmpty()) {
            throw new ApiException("L'utilisateur a déjà une candidature", HttpStatus.CONFLICT);
        }

        Application application = new Application();
        application.setUser(user);
        application.setApplicationStatus(ApplicationStatus.IN_PROGRESS);
        application.setSession(session);
        application.setSubmissionDate(LocalDateTime.now());

        Application savedApplication = applicationRepo.save(application);

        log.info("Candidature créée et soumise avec succès pour l'utilisateur {}", userId);
        return applicationMapper.toResponseDTO(savedApplication);
    }

    @Override
    public Application save(Application application) {
        log.info("Sauvegarde de la candidature ID: {}", application.getId());
        return applicationRepo.save(application);
    }

    @Override
    public Application getFirstApplicationEntityByUserId(Long userId) {
        List<Application> applications = applicationRepo.findAllByUserId(userId);
        if (applications.isEmpty()) {
            throw new ApiException("Aucune candidature trouvée pour cet utilisateur", HttpStatus.NOT_FOUND);
        }
        return applications.get(0);
    }

    /**
     * Auto-assignation d'un agent selon la méthode round-robin
     */
    private void autoAssignAgentRoundRobin(Long applicationId) {
        List<User> agents = userRepo.findByRole(Role.AGENT);
        if (agents.isEmpty()) {
            throw new ApiException("Aucun agent disponible pour l'assignation", HttpStatus.BAD_REQUEST);
        }

        // Sélectionner l'agent avec le moins de candidatures assignées
        User selectedAgent = agents.stream()
                .min((a, b) -> Long.compare(
                        applicationRepo.countByAssignedAgent(a),
                        applicationRepo.countByAssignedAgent(b)))
                .orElse(agents.get(0));

        assignAgentToApplication(applicationId, selectedAgent.getId());
        log.info("Agent {} auto-assigné (round-robin) à la candidature {}", selectedAgent.getId(), applicationId);
    }

    /**
     * Envoie une notification à l'agent assigné
     */
    private void sendNotificationToAgent(Application application) {
        if (application.getAssignedAgent() != null && application.getAssignedAgent().getEmail() != null) {
            String subject = "Nouvelle candidature soumise";
            String body = String.format(
                "Une nouvelle candidature (ID: %d) a été soumise et vous a été assignée. Veuillez la traiter dans les plus brefs délais.",
                application.getId()
            );
            
            try {
                emailService.sendEmail(application.getAssignedAgent().getEmail(), subject, body);
                log.info("Email de notification envoyé à l'agent {}", application.getAssignedAgent().getEmail());
            } catch (Exception e) {
                log.error("Erreur lors de l'envoi de l'email à l'agent ({}): {}", 
                    application.getAssignedAgent().getEmail(), e.getMessage());
            }
        }
    }

    /**
     * Envoie une notification de validation au candidat
     */
    private void sendValidationNotificationToCandidate(Application application) {
        if (application.getUser() != null && application.getUser().getEmail() != null) {
            String subject = "Candidature approuvée";
            String body = String.format(
                "Félicitations ! Votre candidature (ID: %d) a été approuvée. Vous pouvez maintenant procéder au paiement.",
                application.getId()
            );
            
            try {
                emailService.sendEmail(application.getUser().getEmail(), subject, body);
                log.info("Email de validation envoyé au candidat {}", application.getUser().getEmail());
            } catch (Exception e) {
                log.error("Erreur lors de l'envoi de l'email de validation au candidat ({}): {}", 
                    application.getUser().getEmail(), e);
            }
        }
    }

    /**
     * Envoie une notification de rejet au candidat
     */
    private void sendRejectionNotificationToCandidate(Application application, String reason) {
        if (application.getUser() != null && application.getUser().getEmail() != null) {
            String subject = "Candidature rejetée";
            String body = String.format(
                "Nous regrettons de vous informer que votre candidature (ID: %d) a été rejetée.%n" +
                "Raison: %s%n%n" +
                "Vous pouvez faire appel de cette décision si vous le souhaitez.",
                application.getId(), reason != null ? reason : "Non spécifiée"
            );
            
            try {
                emailService.sendEmail(application.getUser().getEmail(), subject, body);
                log.info("Email de rejet envoyé au candidat {}", application.getUser().getEmail());
            } catch (Exception e) {
                log.error("Erreur lors de l'envoi de l'email de rejet au candidat ({})", 
                    application.getUser().getEmail(), e);
            }       
        }
    }
}