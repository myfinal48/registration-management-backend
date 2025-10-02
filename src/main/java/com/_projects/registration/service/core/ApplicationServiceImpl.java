package com._projects.registration.service.core;

import com._projects.registration.dto.core.ApplicationResponseDTO;
import com._projects.registration.dto.core.ApplicationDetailsDTO;
import com._projects.registration.exceptions.ApiException;
import com._projects.registration.mapper.core.ApplicationMapper;
import com._projects.registration.model.core.*;
import com._projects.registration.model.core.enums.ApplicationStatus;
import com._projects.registration.model.core.enums.DocumentType;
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

        if (!(application.getApplicationStatus() == ApplicationStatus.SUBMITTED
                || application.getApplicationStatus() == ApplicationStatus.REJECTED
                || application.getApplicationStatus() == ApplicationStatus.APPROVED)) {
            log.warn("Application {} is not in SUBMITTED, REJECTED or APPROVED status. Current status: {}", applicationId, application.getApplicationStatus());
            throw new ApiException("Application must be in SUBMITTED, REJECTED or APPROVED status to be validated or rejected.", HttpStatus.BAD_REQUEST);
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

    private boolean isReadyForSubmissionInternal(Application application) {
        if (application == null) {
            log.warn("Application is null");
            return false;
        }

        log.info("Checking application {} for submission", application.getId());

        List<StepRegistration> steps = stepRepository.findByApplicationId(application.getId());
        log.info("Number of steps found: {}", steps.size());

        boolean step1Completed = steps.stream()
                .filter(step -> step.getStepNumber() == 1)
                .anyMatch(step -> {
                    log.info("Step 1: status = {}", step.getStatus());
                    return step.getStatus() == StepStatus.IN_PROGRESS || step.getStatus() == StepStatus.VALIDATED;
                });

        boolean step2Completed = steps.stream()
                .filter(step -> step.getStepNumber() == 2)
                .anyMatch(step -> {
                    log.info("Step 2: status = {}", step.getStatus());
                    return step.getStatus() == StepStatus.IN_PROGRESS || step.getStatus() == StepStatus.VALIDATED;
                });

        boolean step3Completed = steps.stream()
                .filter(step -> step.getStepNumber() == 3)
                .anyMatch(step -> {
                    log.info("Step 3: status = {}", step.getStatus());
                    return step.getStatus() == StepStatus.IN_PROGRESS || step.getStatus() == StepStatus.VALIDATED;
                });

        boolean allStepsCompleted = step1Completed && step2Completed && step3Completed;
        log.info("All steps completed: {} (1:{}, 2:{}, 3:{})", allStepsCompleted, step1Completed, step2Completed, step3Completed);

        List<UploadedDocument> documents = documentRepository.findByApplicationId(application.getId());
        log.info("Number of documents found: {}", documents.size());

        DocumentType[] requiredTypes =
                java.util.Arrays.stream(DocumentType.values())
                        .filter(type -> type != DocumentType.DIPLOME_SUP)
                        .toArray(DocumentType[]::new);
        log.info("Required document types: {}", java.util.Arrays.toString(requiredTypes));

        for (UploadedDocument doc : documents) {
            log.info("Document found: type = {}", doc.getType());
        }

        boolean allDocsUploaded = java.util.Arrays.stream(requiredTypes)
                .allMatch(type -> {
                    boolean hasType = documents.stream().anyMatch(doc -> doc.getType() == type);
                    log.info("Type {} found: {}", type, hasType);
                    return hasType;
                });
        log.info("All required documents uploaded: {}", allDocsUploaded);

        boolean majorSelected = application.getPrimaryMajor() != null;
        log.info("Major selected: {} (primaryMajor = {})", majorSelected, application.getPrimaryMajor());

        boolean isReady = allStepsCompleted && allDocsUploaded && majorSelected;
        log.info("Application ready for submission: {}", isReady);

        return isReady;
    }

    @Override
    public void revertToInProgress(Long userId) {
        log.info("Reverting application status to IN_PROGRESS for user {}", userId);

        List<Application> applications = applicationRepository.findAllByUserId(userId);
        if (applications.isEmpty()) {
            throw new ApiException("No application found for user", HttpStatus.NOT_FOUND, null);
        }

        Application application = applications.get(0);
        application.setApplicationStatus(ApplicationStatus.IN_PROGRESS);
        applicationRepository.save(application);

        log.info("Application status reverted to IN_PROGRESS for user {}", userId);
    }

    @Override
    public void resetAllStepsToInProgress(Long userId) {
        log.info("Resetting all steps to IN_PROGRESS for user {}", userId);

        List<Application> applications = applicationRepository.findAllByUserId(userId);
        if (applications.isEmpty()) {
            throw new ApiException("No application found for user", HttpStatus.NOT_FOUND, null);
        }

        Application application = applications.get(0);

        application.setApplicationStatus(ApplicationStatus.IN_PROGRESS);
        applicationRepository.save(application);

        List<StepRegistration> steps = stepRepository.findByApplicationId(application.getId());
        steps.forEach(step -> {
            step.setStatus(StepStatus.IN_PROGRESS);
            step.setLastModifiedDate(LocalDateTime.now());
        });
        stepRepository.saveAll(steps);

        log.info("All steps reset to IN_PROGRESS for user {}", userId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ApplicationResponseDTO> getAllByStatus(ApplicationStatus status) {
        return getAllByStatus(status, false);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ApplicationResponseDTO> getAllByStatus(ApplicationStatus status, boolean includeSteps) {
        List<Application> applications = applicationRepository.findByApplicationStatus(status);
        if (includeSteps) {
            applications.forEach(app -> {
                List<StepRegistration> steps = stepRepository.findByApplicationId(app.getId());
                app.setSteps(steps);
            });
        }
        return applicationMapper.toResponseDTOList(applications);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ApplicationResponseDTO> getAll() {
        return getAll(false);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ApplicationResponseDTO> getAll(boolean includeSteps) {
        List<Application> applications = applicationRepository.findAll();
        if (includeSteps) {
            applications.forEach(app -> {
                List<StepRegistration> steps = stepRepository.findByApplicationId(app.getId());
                app.setSteps(steps);
            });
        }
        return applicationMapper.toResponseDTOList(applications);
    }

    @Override
    @Transactional(readOnly = true)
    public ApplicationResponseDTO getById(Long id) {
        return getById(id, false);
    }

    @Override
    @Transactional(readOnly = true)
    public ApplicationResponseDTO getById(Long id, boolean includeSteps) {
        Application application = applicationRepository.findById(id).orElse(null);
        if (application == null) {
            return null;
        }
        if (includeSteps) {
            List<StepRegistration> steps = stepRepository.findByApplicationId(application.getId());
            application.setSteps(steps);
        }
        return applicationMapper.toResponseDTO(application);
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
                .orElseThrow(() -> new ApiException("Agent not found", HttpStatus.NOT_FOUND, null));

        List<Application> applications = applicationRepository.findByAssignedAgent(agent);
        return applicationMapper.toResponseDTOList(applications);
    }

    @Override
    public void assignAgentToApplication(Long applicationId, Long agentId) {
        log.info("Assigning agent {} to application {}", agentId, applicationId);

        Application application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ApiException("Application not found", HttpStatus.NOT_FOUND, null));

        User agent = userRepository.findById(agentId)
                .orElseThrow(() -> new ApiException("Agent not found", HttpStatus.NOT_FOUND, null));

        if (agent.getRole() != Role.AGENT && agent.getRole() != Role.ADMIN) {
            throw new ApiException("The specified user is not an agent", HttpStatus.BAD_REQUEST, null);
        }

        application.setAssignedAgent(agent);
        applicationRepository.save(application);

        if (agent.getEmail() != null) {
            String candidateName = application.getUser() != null ? (application.getUser().getFirstName() + " " + application.getUser().getLastName()) : "N/A";
            String submissionDate = application.getSubmissionDate() != null ? application.getSubmissionDate().toString() : "N/A";
            String subject = "Nouvelle candidature assignée";
            String body = String.format(
                    "Bonjour,%n%nUne candidature vous a été assignée.%n%nDétails:%n- ID de la candidature: %d%n- Candidat: %s%n- Date de soumission: %s%n%nMerci de procéder à son traitement dans les meilleurs délais.",
                    applicationId,
                    candidateName,
                    submissionDate
            );
            try {
                emailService.sendEmail(agent.getEmail(), subject, body);
                log.info("Email notification sent to assigned agent {}", agent.getEmail());
            } catch (Exception e) {
                log.error("Error sending email to assigned agent ({}): {}",
                        agent.getEmail(), e.getMessage());
            }
        }

        log.info("Agent {} assigned to application {}", agentId, applicationId);
    }

    @Override
    public void reassignAgentToApplication(Long applicationId, Long newAgentId) {
        log.info("Reassigning agent {} to application {}", newAgentId, applicationId);

        Application application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ApiException("Application not found", HttpStatus.NOT_FOUND, null));

        User newAgent = userRepository.findById(newAgentId)
                .orElseThrow(() -> new ApiException("New agent not found", HttpStatus.NOT_FOUND, null));

        if (newAgent.getRole() != Role.AGENT && newAgent.getRole() != Role.ADMIN) {
            throw new ApiException("The specified user is not an agent", HttpStatus.BAD_REQUEST, null);
        }

        User oldAgent = application.getAssignedAgent();

        application.setAssignedAgent(newAgent);
        applicationRepository.save(application);

        if (newAgent.getEmail() != null) {
            String candidateName = application.getUser() != null ? (application.getUser().getFirstName() + " " + application.getUser().getLastName()) : "N/A";
            String submissionDate = application.getSubmissionDate() != null ? application.getSubmissionDate().toString() : "N/A";
            String subjectNew = "Candidature réassignée à votre charge";
            String bodyNew = String.format(
                    "Bonjour,%n%nUne candidature vous a été réassignée.%n%nDétails:%n- ID de la candidature: %d%n- Candidat: %s%n- Date de soumission: %s%n%nMerci de prendre en charge ce dossier.",
                    applicationId,
                    candidateName,
                    submissionDate
            );
            try {
                emailService.sendEmail(newAgent.getEmail(), subjectNew, bodyNew);
                log.info("Reassignment notification sent to new agent {}", newAgent.getEmail());
            } catch (Exception e) {
                log.error("Error sending email to new agent ({}): {}",
                        newAgent.getEmail(), e.getMessage());
            }
        }

        if (oldAgent != null && oldAgent.getEmail() != null) {
            String candidateName = application.getUser() != null ? (application.getUser().getFirstName() + " " + application.getUser().getLastName()) : "N/A";
            String submissionDate = application.getSubmissionDate() != null ? application.getSubmissionDate().toString() : "N/A";
            String subjectOld = "Candidature réassignée";
            String bodyOld = String.format(
                    "Bonjour,%n%nLa candidature que vous suiviez a été réassignée à un autre agent.%n%nDétails:%n- ID de la candidature: %d%n- Candidat: %s%n- Date de soumission: %s",
                    applicationId,
                    candidateName,
                    submissionDate
            );
            try {
                emailService.sendEmail(oldAgent.getEmail(), subjectOld, bodyOld);
                log.info("Reassignment notification sent to previous agent {}", oldAgent.getEmail());
            } catch (Exception e) {
                log.error("Error sending email to previous agent ({}): {}",
                        oldAgent.getEmail(), e.getMessage());
            }
        }

        log.info("Agent {} reassigned to application {}", newAgentId, applicationId);
    }

    @Override
    public ApplicationResponseDTO createApplication(Long userId, Long sessionId) {
        log.info("Creating and submitting a new application for user {} and session {}", userId, sessionId);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException("User not found", HttpStatus.NOT_FOUND, null));

        Session session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ApiException("Session not found", HttpStatus.NOT_FOUND, null));

        if (!applicationRepository.findAllByUserId(userId).isEmpty()) {
            throw new ApiException("User already has an application", HttpStatus.CONFLICT, null);
        }

        Application application = new Application();
        application.setUser(user);
        application.setApplicationStatus(ApplicationStatus.IN_PROGRESS);
        application.setSession(session);
        application.setSubmissionDate(LocalDateTime.now());

        Application savedApplication = applicationRepository.save(application);

        log.info("Application created and submitted successfully for user {}", userId);
        return applicationMapper.toResponseDTO(savedApplication);
    }

    @Override
    public void submitApplication(Long applicationId) {
        submitApplication(applicationId, null, null);
    }

    public void submitApplication(Long applicationId, Long primaryMajorId, Long secondaryMajorId) {
        log.info("Submitting application {} with majors: primary={}, secondary={}", applicationId, primaryMajorId, secondaryMajorId);

        Application application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ApiException("Application not found", HttpStatus.NOT_FOUND, null));

        if (application.getApplicationStatus() == ApplicationStatus.SUBMITTED) {
            throw new ApiException("Application already submitted", HttpStatus.CONFLICT, null);
        }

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
                    "Application not ready for submission. Please complete all steps, upload all required documents and select a major",
                    HttpStatus.BAD_REQUEST,
                    null
            );
        }

        application.setApplicationStatus(ApplicationStatus.SUBMITTED);
        application.setSubmissionDate(LocalDateTime.now());
        applicationRepository.save(application);

        try {
            autoAssignAgentRoundRobin(application.getId());
            log.info("Agent auto-assigned to application {}", application.getId());
        } catch (Exception e) {
            log.warn("Failed to auto-assign agent for application {}: {}", application.getId(), e.getMessage());
        }

        sendNotificationToAgent(application);

        log.info("Application submitted successfully {}", applicationId);
    }

    public void forceSubmitApplication(Long applicationId, Long primaryMajorId, Long secondaryMajorId) {
        log.info("ADMIN - Force submission of application {} with majors: primary={}, secondary={}", applicationId, primaryMajorId, secondaryMajorId);

        Application application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ApiException("Application not found", HttpStatus.NOT_FOUND, null));

        if (application.getApplicationStatus() == ApplicationStatus.SUBMITTED) {
            throw new ApiException("Application already submitted", HttpStatus.CONFLICT, null);
        }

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

        log.warn("ADMIN force the submission of application {} without complete validation", applicationId);

        application.setApplicationStatus(ApplicationStatus.SUBMITTED);
        application.setSubmissionDate(LocalDateTime.now());
        applicationRepository.save(application);

        try {
            autoAssignAgentRoundRobin(application.getId());
            log.info("Agent auto-assigned to forced application {}", application.getId());
        } catch (Exception e) {
            log.warn("Failed to auto-assign agent for forced application {}: {}", application.getId(), e.getMessage());
        }
        sendNotificationToAgent(application);

        log.info("ADMIN - Forced application {} submitted successfully", applicationId);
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
        log.info("Deleting application {}", id);

        if (!applicationRepository.existsById(id)) {
            throw new ApiException("Application not found", HttpStatus.NOT_FOUND, null);
        }

        applicationRepository.deleteById(id);
        log.info("Application {} deleted successfully", id);
    }

    @Override
    public void markAsPaid(Long applicationId) {
        log.info("Marking application {} as paid", applicationId);

        Application application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ApiException("Application not found", HttpStatus.NOT_FOUND, null));

        if (application.getApplicationStatus() != ApplicationStatus.APPROVED) {
            throw new ApiException("Only approved applications can be marked as paid", HttpStatus.BAD_REQUEST, null);
        }

        application.setApplicationStatus(ApplicationStatus.PAID);
        applicationRepository.save(application);

        log.info("Application {} marked as paid successfully", applicationId);
    }

    private void autoAssignAgentRoundRobin(Long applicationId) {
        List<User> agents = userRepository.findByRole(Role.AGENT);
        if (agents.isEmpty()) {
            throw new ApiException("No agents available for assignment", HttpStatus.BAD_REQUEST, null);
        }

        User selectedAgent = agents.stream()
                .min((a, b) -> Long.compare(
                        applicationRepository.countByAssignedAgent(a),
                        applicationRepository.countByAssignedAgent(b)))
                .orElse(agents.get(0));

        assignAgentToApplication(applicationId, selectedAgent.getId());
        log.info("Agent {} auto-assigned (round-robin) to application {}", selectedAgent.getId(), applicationId);
    }

    private void sendNotificationToAgent(Application application) {
        if (application.getAssignedAgent() != null && application.getAssignedAgent().getEmail() != null) {
            String candidateName = application.getUser() != null ? (application.getUser().getFirstName() + " " + application.getUser().getLastName()) : "N/A";
            String submissionDate = application.getSubmissionDate() != null ? application.getSubmissionDate().toString() : "N/A";
            String subject = "Nouvelle candidature soumise et assignée";
            String body = String.format(
                    "Bonjour,%n%nUne nouvelle candidature a été soumise et vous a été assignée.%n%nDétails:%n- ID de la candidature: %d%n- Candidat: %s%n- Date de soumission: %s%n%nMerci de procéder à son traitement dans les meilleurs délais.",
                    application.getId(),
                    candidateName,
                    submissionDate
            );

            try {
                emailService.sendEmail(application.getAssignedAgent().getEmail(), subject, body);
                log.info("Email notification sent to agent {}", application.getAssignedAgent().getEmail());
            } catch (Exception e) {
                log.error("Error sending email to agent ({}): {}", 
                    application.getAssignedAgent().getEmail(), e.getMessage());
            }
        }
    }

    private void sendValidationNotificationToCandidate(Application application) {
        if (application.getUser() != null && application.getUser().getEmail() != null) {
            String candidateName = application.getUser().getFirstName() + " " + application.getUser().getLastName();
            String subject = "Décision relative à votre candidature – approuvée";
            String sessionName = application.getSession() != null && application.getSession().getName() != null ? application.getSession().getName() : "N/A";
            String primaryMajorName = application.getPrimaryMajor() != null && application.getPrimaryMajor().getName() != null ? application.getPrimaryMajor().getName() : "N/A";
            String secondaryPart = (application.getSecondaryMajor() != null && application.getSecondaryMajor().getName() != null)
                    ? String.format("%n- Filière secondaire: %s", application.getSecondaryMajor().getName())
                    : "";
            String body = String.format(
                "Bonjour %s,%n%nNous avons le plaisir de vous informer que votre candidature (ID: %d) a été approuvée.%n%nDétails:%n- Session: %s%n- Filière: %s%s%n%nVous pouvez désormais procéder au paiement selon les modalités indiquées dans votre espace candidat.%n%nCordialement.",
                candidateName,
                application.getId(),
                sessionName,
                primaryMajorName,
                secondaryPart
            );
            try {
                emailService.sendEmail(application.getUser().getEmail(), subject, body);
                log.info("Email validation notification sent to candidate {}", application.getUser().getEmail());
            } catch (Exception e) {
                log.error("Error sending email validation notification to candidate ({}): {}", 
                    application.getUser().getEmail(), e.getMessage());
            }
        }
    }
    private void sendRejectionNotificationToCandidate(Application application, String reason) {
        if (application.getUser() != null && application.getUser().getEmail() != null) {
            String candidateName = application.getUser().getFirstName() + " " + application.getUser().getLastName();
            String subject = "Décision relative à votre candidature – rejetée";
            String sessionName = application.getSession() != null && application.getSession().getName() != null ? application.getSession().getName() : "N/A";
            String primaryMajorName = application.getPrimaryMajor() != null && application.getPrimaryMajor().getName() != null ? application.getPrimaryMajor().getName() : "N/A";
            String secondaryPart = (application.getSecondaryMajor() != null && application.getSecondaryMajor().getName() != null)
                    ? String.format("%n- Filière secondaire: %s", application.getSecondaryMajor().getName())
                    : "";
            String body = String.format(
                "Bonjour %s,%n%nNous vous informons que votre candidature (ID: %d) a été rejetée.%nMotif: %s%n%nDétails:%n- Session: %s%n- Filière: %s%s%n%nNous vous invitons à postuler à la prochaine session.%n%nCordialement.",
                candidateName,
                application.getId(),
                reason != null ? reason : "Non précisé",
                sessionName,
                primaryMajorName,
                secondaryPart
            );
            try {
                emailService.sendEmail(application.getUser().getEmail(), subject, body);
                log.info("Email rejection notification sent to candidate {}", application.getUser().getEmail());
            } catch (Exception e) {
                log.error("Error sending email rejection notification to candidate ({}): {}", 
                    application.getUser().getEmail(), e.getMessage());
            }
        }
    }

    @Override
    @Transactional(readOnly = true)
    public ApplicationDetailsDTO getApplicationDetails(Long applicationId) {
        log.info("[START] Getting complete application details for ID: {}", applicationId);

        Application application = applicationRepository.findById(applicationId)
                .orElse(null);
        
        if (application == null) {
            log.warn("Application not found with ID: {}", applicationId);
            return null;
        }

        ApplicationResponseDTO applicationDto = applicationMapper.toResponseDTO(application);
        
        User user = application.getUser();
        
        List<StepRegistration> steps = stepRepository.findByApplicationId(applicationId);
        
        List<UploadedDocument> documents = documentRepository.findByApplicationId(applicationId);
        
        Major primaryMajor = application.getPrimaryMajor();
        Major secondaryMajor = application.getSecondaryMajor();

        ApplicationDetailsDTO details = ApplicationDetailsDTO.builder()
                .application(applicationDto)
                .user(applicationMapper.toUserDTO(user))
                .steps(applicationMapper.toStepRegistrationDTOList(steps))
                .documents(applicationMapper.toDocumentDTOList(documents))
                .primaryMajor(primaryMajor != null ? applicationMapper.toMajorDTO(primaryMajor) : null)
                .secondaryMajor(secondaryMajor != null ? applicationMapper.toMajorDTO(secondaryMajor) : null)
                .build();

        log.info("[END] Successfully retrieved complete application details for ID: {}", applicationId);
        return details;
    }
    }