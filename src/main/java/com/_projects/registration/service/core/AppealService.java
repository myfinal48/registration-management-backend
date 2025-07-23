package com._projects.registration.service.core;

import com._projects.registration.model.core.Application;
import com._projects.registration.model.core.enums.ApplicationStatus;
import com._projects.registration.repository.core.ApplicationRepository;
import com._projects.registration.repository.core.AppealRepository;
import com._projects.registration.repository.core.UploadedDocumentRepository;
import com._projects.registration.model.core.Appeal;
import com._projects.registration.dto.core.AppealResponseDTO;
import com._projects.registration.dto.core.AppealAdminResponseDTO;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDateTime;
import java.util.List;
import com._projects.registration.service.email.EmailService;

@Service
@RequiredArgsConstructor
public class AppealService {
    private final ApplicationRepository applicationRepo;
    private final AppealRepository appealRepo;
    private final UploadedDocumentRepository documentRepo;
    private final EmailService emailService;
    private static final Logger logger = LoggerFactory.getLogger(AppealService.class);

    private void notifyByEmail(String recipient, String subject, String body, String context) {
        if (recipient == null) return;
        try {
            emailService.sendEmail(recipient, subject, body);
        } catch (Exception e) {
            logger.error("Erreur lors de l'envoi de l'email ({}): {} | contexte: {}", recipient, e.getMessage(), context);
        }
    }

    @Transactional
    public AppealResponseDTO submitAppeal(Long userId, String reason, Long stepId, java.util.List<Long> documentIds) {
        java.util.List<Application> apps = applicationRepo.findAllByUserId(userId);
        if (apps.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found");
        }
        Application app = apps.get(0);
        boolean canAppeal = false;
        if (app.getApplicationStatus() == ApplicationStatus.REJECTED) {
            canAppeal = true;
        }
        // Recours sur une étape rejetée
        if (stepId != null) {
            var step = app.getSteps().stream().filter(s -> s.getId().equals(stepId)).findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Step not found for this application"));
            if (step.getStatus() == com._projects.registration.model.core.enums.StepStatus.REJECTED) {
                canAppeal = true;
            }
        }
        // Recours sur un document rejeté
        if (documentIds != null && !documentIds.isEmpty()) {
            List<com._projects.registration.model.core.UploadedDocument> docs = documentRepo.findByApplicationId(app.getId());
            boolean anyRejected = docs.stream()
                .filter(d -> documentIds.contains(d.getId()))
                .anyMatch(d -> d.getStatus() == com._projects.registration.model.core.enums.DocumentStatus.REJECTED);
            if (anyRejected) {
                canAppeal = true;
            }
        }
        if (!canAppeal) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Appeal is only allowed for rejected application, step, or document");
        }
        boolean alreadyAppealed = app.getAppeals().stream().anyMatch(a -> !a.isResolved());
        if (alreadyAppealed) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "An appeal has already been submitted for this application");
        }
        Appeal appeal = new Appeal();
        appeal.setApplication(app);
        appeal.setReason(reason);
        appeal.setAppealDate(LocalDateTime.now());
        appeal.setResolved(false);
        appeal.setApproved(false);
        if (stepId != null) {
            var step = app.getSteps().stream().filter(s -> s.getId().equals(stepId)).findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Step not found for this application"));
            appeal.setStep(step);
        }
        // Lier les documents au recours si besoin
        if (documentIds != null && !documentIds.isEmpty()) {
            var docs = documentRepo.findAllById(documentIds);
            appeal.setDocuments(docs);
        }
        appealRepo.save(appeal);
        logger.info("Appeal submitted for application {} by user {}", app.getId(), userId);
        // Envoi d'un email à l'agent attribué à la candidature
        if (app.getAssignedAgent() != null && app.getAssignedAgent().getEmail() != null) {
            String subject = "Nouveau recours soumis";
            String body = "Un candidat vient de soumettre un recours. Veuillez le traiter.";
            notifyByEmail(app.getAssignedAgent().getEmail(), subject, body, "notification agent");
        }
        return toDTO(appeal);
    }

    @Transactional
    public AppealResponseDTO respondToAppeal(Long applicationId, String response, boolean approved) {
        Application app = applicationRepo.findById(applicationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found"));
        Appeal appeal = app.getAppeals().stream().filter(a -> !a.isResolved()).findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "No pending appeal to respond to"));
        appeal.setResponse(response);
        appeal.setResponseDate(LocalDateTime.now());
        appeal.setResolved(true);
        appeal.setApproved(approved);
        if (approved) {
            app.setApplicationStatus(ApplicationStatus.APPROVED);
        } else {
            app.setApplicationStatus(ApplicationStatus.REJECTED);
        }
        appealRepo.save(appeal);
        applicationRepo.save(app);
        logger.info("Appeal {} responded for application {}: approved={}", appeal.getId(), app.getId(), approved);
        // Envoi d'un email au candidat
        if (app.getUser() != null && app.getUser().getEmail() != null) {
            String subject = approved ? "Votre recours a été accepté" : "Votre recours a été rejeté";
            String body = approved ? "Félicitations, votre recours a été accepté." : "Nous sommes désolés, votre recours a été rejeté.";
            notifyByEmail(app.getUser().getEmail(), subject, body, "notification candidat");
        }
        return toDTO(appeal);
    }

    public java.util.List<AppealAdminResponseDTO> getAll() {
        return appealRepo.findAll().stream().map(this::toAdminDTO).toList();
    }

    public AppealAdminResponseDTO getById(Long id) {
        return appealRepo.findById(id).map(this::toAdminDTO).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Appeal not found"));
    }

    // Get appeals for a specific candidate
    public List<AppealResponseDTO> getAppealsByCandidate(Long userId) {
        return appealRepo.findByApplicationUserId(userId).stream()
                .map(this::toDTO)
                .toList();
    }

    private AppealResponseDTO toDTO(Appeal appeal) {
        AppealResponseDTO dto = new AppealResponseDTO();
        dto.setId(appeal.getId());
        dto.setReason(appeal.getReason());
        dto.setAppealDate(appeal.getAppealDate());
        dto.setResponse(appeal.getResponse());
        dto.setResponseDate(appeal.getResponseDate());
        dto.setResolved(appeal.isResolved());
        dto.setApproved(appeal.isApproved());
        
        // Ajouter les IDs des documents liés
        if (appeal.getDocuments() != null && !appeal.getDocuments().isEmpty()) {
            dto.setDocumentIds(appeal.getDocuments().stream()
                .map(doc -> doc.getId())
                .toList());
        }
        return dto;
    }

    private AppealAdminResponseDTO toAdminDTO(Appeal appeal) {
        AppealAdminResponseDTO dto = new AppealAdminResponseDTO();
        dto.setId(appeal.getId());
        dto.setApplicationId(appeal.getApplication() != null ? appeal.getApplication().getId() : null);
        dto.setStepId(appeal.getStep() != null ? appeal.getStep().getId() : null);
        dto.setReason(appeal.getReason());
        dto.setAppealDate(appeal.getAppealDate());
        dto.setResponse(appeal.getResponse());
        dto.setResponseDate(appeal.getResponseDate());
        dto.setResolved(appeal.isResolved());
        dto.setApproved(appeal.isApproved());
        return dto;
    }
} 