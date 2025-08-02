package com._projects.registration.service.core;

import com._projects.registration.dto.core.ApplicationResponseDTO;
import com._projects.registration.exceptions.ApiException;
import com._projects.registration.mapper.core.ApplicationMapper;
import com._projects.registration.model.core.*;
import com._projects.registration.model.core.enums.ApplicationStatus;
import com._projects.registration.model.core.enums.StepStatus;
import com._projects.registration.model.security.Role;
import com._projects.registration.model.security.User;
import com._projects.registration.repository.core.ApplicationRepository;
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
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Implémentation du service de gestion des candidatures
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class ApplicationServiceImpl implements ApplicationService {

    private final ApplicationRepository applicationRepository;
    private final StepRegistrationRepository stepRepository;
    private final UploadedDocumentRepository documentRepository;
    private final SessionRepository sessionRepository;
    private final UserRepository userRepository;
    private final EmailService emailService;
    private final StepRegistrationService stepRegistrationService;
    private final ApplicationMapper applicationMapper;

    @Override
    public void validateOrRejectApplication(Long applicationId, Long agentId, ApplicationStatus status, String comment) {
        log.info("[START] Agent {} attempts to {} application {} with comment: '{}'", agentId, status, applicationId, comment);

        Application application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ApiException("Application not found", HttpStatus.NOT_FOUND));
        log.debug("Found application {}", applicationId);

        if (application.getApplicationStatus() != ApplicationStatus.SUBMITTED) {
            log.warn("Application {} is not in SUBMITTED status. Current status: {}", applicationId, application.getApplicationStatus());
            throw new ApiException("Application must be in SUBMITTED status to be validated or rejected.", HttpStatus.BAD_REQUEST);
        }

        if (status == ApplicationStatus.APPROVED) {
            log.debug("Proceeding with validation for application {}", applicationId);
            validateApplication(application, agentId);
        } else if (status == ApplicationStatus.REJECTED) {
            log.debug("Proceeding with rejection for application {}", applicationId);
            rejectApplication(application, agentId, comment);
        } else {
            log.error("Invalid status '{}' provided for application {}", status, applicationId);
            throw new ApiException("Invalid status provided for validation/rejection.", HttpStatus.BAD_REQUEST);
        }
        log.info("[END] Finished processing validation/rejection for application {}", applicationId);
    }

    private void validateApplication(Application application, Long agentId) {
        log.info("[START] Validating application {}", application.getId());
        List<StepRegistration> steps = stepRepository.findByApplicationId(application.getId());
        log.debug("Found {} steps for application {}", steps.size(), application.getId());

        boolean allStepsValidated = steps.stream()
                .allMatch(step -> step.getStatus() == StepStatus.VALIDATED);
        log.debug("Are all steps validated? {}", allStepsValidated);

        if (!allStepsValidated) {
            log.warn("Validation failed for application {}: Not all steps are validated.", application.getId());
            throw new ApiException("All steps must be validated before approving the application", HttpStatus.BAD_REQUEST);
        }

        application.setApplicationStatus(ApplicationStatus.APPROVED);
        log.debug("Updating application {} status to APPROVED", application.getId());
        applicationRepository.save(application);
        log.debug("Saved application {}", application.getId());

        sendValidationNotificationToCandidate(application);
        log.info("[END] Application {} approved by agent {}", application.getId(), agentId);
    }

    private void rejectApplication(Application application, Long agentId, String reason) {
        log.info("[START] Rejecting application {} with reason: '{}'", application.getId(), reason);
        if (!StringUtils.hasText(reason)) {
            log.warn("Rejection failed for application {}: No reason provided.", application.getId());
            throw new ApiException("A reason is required to reject an application.", HttpStatus.BAD_REQUEST);
        }

        application.setApplicationStatus(ApplicationStatus.REJECTED);
        application.setRejectionReason(reason);
        log.debug("Updating application {} status to REJECTED", application.getId());
        applicationRepository.save(application);
        log.debug("Saved application {}", application.getId());

        sendRejectionNotificationToCandidate(application, reason);
        log.info("[END] Application {} rejected by agent {} with reason: {}", application.getId(), agentId, reason);
    }

    @Override
    public boolean isReadyForSubmission(Long userId) {
        return stepRegistrationService.isReadyForSubmission(userId);
    }

    /**
     * Vérifie si une candidature est prête pour la soumission (logique interne)
     */
    private boolean isReadyForSubmissionInternal(Application application) {
        if (application == null) {
            log.warn("Application is null");
            return false;
        }

        log.info("Vérification de la candidature {} pour soumission", application.getId());

        // Vérification des étapes 1, 2, 3 - doivent être IN_PROGRESS ou VALIDATED
        List<StepRegistration> steps = stepRepository.findByApplicationId(application.getId());
        log.info("Nombre d'étapes trouvées: {}", steps.size());

        boolean step1Completed = steps.stream()
                .filter(step -> step.getStepNumber() == 1)
                .anyMatch(step -> {
                    log.info("Étape 1: status = {}", step.getStatus());
                    return step.getStatus() == StepStatus.IN_PROGRESS || step.getStatus() == StepStatus.VALIDATED;
                });

        boolean step2Completed = steps.stream()
                .filter(step -> step.getStepNumber() == 2)
                .anyMatch(step -> {
                    log.info("Étape 2: status = {}", step.getStatus());
                    return step.getStatus() == StepStatus.IN_PROGRESS || step.getStatus() == StepStatus.VALIDATED;
                });

        boolean step3Completed = steps.stream()
                .filter(step -> step.getStepNumber() == 3)
                .anyMatch(step -> {
                    log.info("Étape 3: status = {}", step.getStatus());
                    return step.getStatus() == StepStatus.IN_PROGRESS || step.getStatus() == StepStatus.VALIDATED;
                });

        boolean allStepsCompleted = step1Completed && step2Completed && step3Completed;
        log.info("Toutes les étapes complétées: {} (1:{}, 2:{}, 3:{})", allStepsCompleted, step1Completed, step2Completed, step3Completed);

        // Vérification des documents - tous les types requis doivent être uploadés (sauf DIPLOME_SUP qui est optionnel)
        List<UploadedDocument> documents = documentRepository.findByApplicationId(application.getId());
        log.info("Nombre de documents trouvés: {}", documents.size());

        com._projects.registration.model.core.enums.DocumentType[] requiredTypes =
                java.util.Arrays.stream(com._projects.registration.model.core.enums.DocumentType.values())
                        .filter(type -> type != com._projects.registration.model.core.enums.DocumentType.DIPLOME_SUP)
                        .toArray(com._projects.registration.model.core.enums.DocumentType[]::new);
        log.info("Types de documents requis: {}", java.util.Arrays.toString(requiredTypes));

        for (UploadedDocument doc : documents) {
            log.info("Document trouvé: type = {}", doc.getType());
        }

        boolean allDocsUploaded = java.util.Arrays.stream(requiredTypes)
                .allMatch(type -> {
                    boolean hasType = documents.stream().anyMatch(doc -> doc.getType() == type);
                    log.info("Type {} présent: {}", type, hasType);
                    return hasType;
                });
        log.info("Tous les documents requis uploadés: {}", allDocsUploaded);

        // Vérification de la filière principale
        boolean majorSelected = application.getPrimaryMajor() != null;
        log.info("Filière principale sélectionnée: {} (primaryMajor = {})", majorSelected, application.getPrimaryMajor());

        boolean isReady = allStepsCompleted && allDocsUploaded && majorSelected;
        log.info("Candidature prête pour soumission: {}", isReady);

        return isReady;
    }

    @Override
    public void revertToInProgress(Long userId) {
        log.info("Remise au statut IN_PROGRESS pour l'utilisateur {}", userId);

        List<Application> applications = applicationRepository.findAllByUserId(userId);
        if (applications.isEmpty()) {
            throw new ApiException("Aucune candidature trouvée pour cet utilisateur", HttpStatus.NOT_FOUND, null);
        }

        Application application = applications.get(0);
        application.setApplicationStatus(ApplicationStatus.IN_PROGRESS);
        applicationRepository.save(application);

        log.info("Statut de candidature remis à IN_PROGRESS pour l'utilisateur {}", userId);
    }

    @Override
    public void resetAllStepsToInProgress(Long userId) {
        log.info("Réinitialisation de toutes les étapes pour l'utilisateur {}", userId);

        List<Application> applications = applicationRepository.findAllByUserId(userId);
        if (applications.isEmpty()) {
            throw new ApiException("Aucune candidature trouvée pour cet utilisateur", HttpStatus.NOT_FOUND, null);
        }

        Application application = applications.get(0);

        // Remise du statut de candidature à IN_PROGRESS
        application.setApplicationStatus(ApplicationStatus.IN_PROGRESS);
        applicationRepository.save(application);

        // Remise de toutes les étapes à IN_PROGRESS
        List<StepRegistration> steps = stepRepository.findByApplicationId(application.getId());
        steps.forEach(step -> {
            step.setStatus(StepStatus.IN_PROGRESS);
            step.setLastModifiedDate(LocalDateTime.now());
        });
        stepRepository.saveAll(steps);

        log.info("Toutes les étapes réinitialisées à IN_PROGRESS pour l'utilisateur {}", userId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ApplicationResponseDTO> getAllByStatus(ApplicationStatus status) {
        List<Application> applications = applicationRepository.findByApplicationStatus(status);
        return applicationMapper.toResponseDTOList(applications);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ApplicationResponseDTO> getAll() {
        List<Application> applications = applicationRepository.findAll();
        return applicationMapper.toResponseDTOList(applications);
    }

    @Override
    @Transactional(readOnly = true)
    public ApplicationResponseDTO getById(Long id) {
        return applicationRepository.findById(id)
                .map(applicationMapper::toResponseDTO)
                .orElse(null);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ApplicationResponseDTO> getApplicationsByCandidate(Long userId) {
        List<Application> applications = applicationRepository.findAllByUserId(userId);
        return applicationMapper.toResponseDTOList(applications);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ApplicationResponseDTO> getApplicationsByAgent(Long agentId) {
        User agent = userRepository.findById(agentId)
                .orElseThrow(() -> new ApiException("Agent non trouvé", HttpStatus.NOT_FOUND, null));

        List<Application> applications = applicationRepository.findByAssignedAgent(agent);
        return applicationMapper.toResponseDTOList(applications);
    }

    @Override
    public void assignAgentToApplication(Long applicationId, Long agentId) {
        log.info("Assignation de l'agent {} à la candidature {}", agentId, applicationId);

        Application application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ApiException("Candidature non trouvée", HttpStatus.NOT_FOUND, null));

        User agent = userRepository.findById(agentId)
                .orElseThrow(() -> new ApiException("Agent non trouvé", HttpStatus.NOT_FOUND, null));

        if (agent.getRole() != Role.AGENT && agent.getRole() != Role.ADMIN) {
            throw new ApiException("L'utilisateur spécifié n'est pas un agent", HttpStatus.BAD_REQUEST, null);
        }

        application.setAssignedAgent(agent);
        applicationRepository.save(application);

        log.info("Agent {} assigné avec succès à la candidature {}", agentId, applicationId);
    }

    @Override
    public void reassignAgentToApplication(Long applicationId, Long newAgentId) {
        log.info("Réassignation de l'agent {} à la candidature {}", newAgentId, applicationId);

        Application application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ApiException("Candidature non trouvée", HttpStatus.NOT_FOUND, null));

        User newAgent = userRepository.findById(newAgentId)
                .orElseThrow(() -> new ApiException("Nouvel agent non trouvé", HttpStatus.NOT_FOUND, null));

        if (newAgent.getRole() != Role.AGENT && newAgent.getRole() != Role.ADMIN) {
            throw new ApiException("L'utilisateur spécifié n'est pas un agent", HttpStatus.BAD_REQUEST, null);
        }

        application.setAssignedAgent(newAgent);
        applicationRepository.save(application);

        log.info("Agent {} réassigné avec succès à la candidature {}", newAgentId, applicationId);
    }

    @Override
    public ApplicationResponseDTO createApplication(Long userId, Long sessionId) {
        log.info("Création et soumission d'une nouvelle candidature pour l'utilisateur {} et la session {}", userId, sessionId);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException("Utilisateur non trouvé", HttpStatus.NOT_FOUND, null));

        Session session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ApiException("Session non trouvée", HttpStatus.NOT_FOUND, null));

        // Vérifier qu'il n'y a pas déjà une candidature pour cet utilisateur
        if (!applicationRepository.findAllByUserId(userId).isEmpty()) {
            throw new ApiException("L'utilisateur a déjà une candidature", HttpStatus.CONFLICT, null);
        }

        Application application = new Application();
        application.setUser(user);
        application.setApplicationStatus(ApplicationStatus.IN_PROGRESS);
        application.setSession(session);
        application.setSubmissionDate(LocalDateTime.now());

        Application savedApplication = applicationRepository.save(application);

        log.info("Candidature créée et soumise avec succès pour l'utilisateur {}", userId);
        return applicationMapper.toResponseDTO(savedApplication);
    }

    @Override
    public void submitApplication(Long applicationId) {
        submitApplication(applicationId, null, null);
    }

    public void submitApplication(Long applicationId, Long primaryMajorId, Long secondaryMajorId) {
        log.info("Tentative de soumission de candidature {} avec majors: primary={}, secondary={}", applicationId, primaryMajorId, secondaryMajorId);

        Application application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ApiException("Aucune candidature trouvée", HttpStatus.NOT_FOUND, null));

        if (application.getApplicationStatus() == ApplicationStatus.SUBMITTED) {
            throw new ApiException("Cette candidature a déjà été soumise", HttpStatus.CONFLICT, null);
        }

        // Assigner les majors si fournis
        if (primaryMajorId != null) {
            Major primaryMajor = new Major();
            primaryMajor.setId(primaryMajorId);
            application.setPrimaryMajor(primaryMajor);
        }
        if (secondaryMajorId != null) {
            Major secondaryMajor = new Major();
            secondaryMajor.setId(secondaryMajorId);
            application.setSecondaryMajor(secondaryMajor);
        }

        if (!isReadyForSubmissionInternal(application)) {
            throw new ApiException(
                    "Candidature non prête pour la soumission. Veuillez compléter toutes les étapes, télécharger tous les documents requis et sélectionner une filière",
                    HttpStatus.BAD_REQUEST,
                    null
            );
        }

        application.setApplicationStatus(ApplicationStatus.SUBMITTED);
        application.setSubmissionDate(LocalDateTime.now());
        applicationRepository.save(application);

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

    public void forceSubmitApplication(Long applicationId, Long primaryMajorId, Long secondaryMajorId) {
        log.info("ADMIN - Tentative de soumission forcée de candidature {} avec majors: primary={}, secondary={}", applicationId, primaryMajorId, secondaryMajorId);

        Application application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ApiException("Aucune candidature trouvée", HttpStatus.NOT_FOUND, null));

        if (application.getApplicationStatus() == ApplicationStatus.SUBMITTED) {
            throw new ApiException("Cette candidature a déjà été soumise", HttpStatus.CONFLICT, null);
        }

        // Assigner les majors si fournis
        if (primaryMajorId != null) {
            Major primaryMajor = new Major();
            primaryMajor.setId(primaryMajorId);
            application.setPrimaryMajor(primaryMajor);
        }
        if (secondaryMajorId != null) {
            Major secondaryMajor = new Major();
            secondaryMajor.setId(secondaryMajorId);
            application.setSecondaryMajor(secondaryMajor);
        }

        // ADMIN peut forcer la soumission sans validation des conditions
        log.warn("ADMIN force la soumission de la candidature {} sans validation complète", applicationId);

        application.setApplicationStatus(ApplicationStatus.SUBMITTED);
        application.setSubmissionDate(LocalDateTime.now());
        applicationRepository.save(application);

        // Auto-assignation d'un agent
        try {
            autoAssignAgentRoundRobin(application.getId());
            log.info("Agent auto-assigné à la candidature forcée {}", application.getId());
        } catch (Exception e) {
            log.warn("Échec de l'auto-assignation d'agent pour la candidature forcée {}: {}", application.getId(), e.getMessage());
        }

        // Envoi d'email à l'agent assigné
        sendNotificationToAgent(application);

        log.info("ADMIN - Candidature forcée soumise avec succès {}", applicationId);
    }

    @Override
    public Application save(Application application) {
        return applicationRepository.save(application);
    }

    @Override
    @Transactional(readOnly = true)
    public ApplicationResponseDTO getApplicationByUserAndSession(Long userId, Long sessionId) {
        return applicationRepository.findByUserIdAndSessionId(userId, sessionId)
                .map(applicationMapper::toResponseDTO)
                .orElse(null);
    }

    @Override
    @Transactional(readOnly = true)
    public Application getFirstApplicationEntityByUserId(Long userId) {
        List<Application> applications = applicationRepository.findAllByUserId(userId);
        return applications.isEmpty() ? null : applications.get(0);
    }

    @Override
    public void deleteById(Long id) {
        log.info("Suppression de la candidature {}", id);

        if (!applicationRepository.existsById(id)) {
            throw new ApiException("Candidature non trouvée", HttpStatus.NOT_FOUND, null);
        }

        applicationRepository.deleteById(id);
        log.info("Candidature {} supprimée avec succès", id);
    }

    @Override
    public void markAsPaid(Long applicationId) {
        log.info("Marquage de la candidature {} comme payée", applicationId);

        Application application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ApiException("Candidature non trouvée", HttpStatus.NOT_FOUND, null));

        if (application.getApplicationStatus() != ApplicationStatus.APPROVED) {
            throw new ApiException("Seules les candidatures approuvées peuvent être marquées comme payées", HttpStatus.BAD_REQUEST, null);
        }

        application.setApplicationStatus(ApplicationStatus.PAID);
        applicationRepository.save(application);

        log.info("Candidature {} marquée comme payée avec succès", applicationId);
    }

    /**
     * Auto-assignation d'un agent selon la méthode round-robin
     */
    private void autoAssignAgentRoundRobin(Long applicationId) {
        List<User> agents = userRepository.findByRole(Role.AGENT);
        if (agents.isEmpty()) {
            throw new ApiException("Aucun agent disponible pour l'assignation", HttpStatus.BAD_REQUEST, null);
        }

        // Sélectionner l'agent avec le moins de candidatures assignées
        User selectedAgent = agents.stream()
                .min((a, b) -> Long.compare(
                        applicationRepository.countByAssignedAgent(a),
                        applicationRepository.countByAssignedAgent(b)))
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
                    application.getUser().getEmail(), e.getMessage());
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
                "Nous regrettons de vous informer que votre candidature (ID: %d) a été rejetée.\nRaison: %s\n\nVous pouvez faire appel de cette décision si vous le souhaitez.",
                application.getId(), reason != null ? reason : "Non spécifiée"
            );
            
            try {
                emailService.sendEmail(application.getUser().getEmail(), subject, body);
                log.info("Email de rejet envoyé au candidat {}", application.getUser().getEmail());
            } catch (Exception e) {
                log.error("Erreur lors de l'envoi de l'email de rejet au candidat ({}): {}", 
                    application.getUser().getEmail(), e.getMessage());
            }
        }
    }
}