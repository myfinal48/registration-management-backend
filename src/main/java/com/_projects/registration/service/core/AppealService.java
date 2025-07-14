package com._projects.registration.service.core;

import com._projects.registration.model.core.CandidateApplication;
import com._projects.registration.model.core.enums.ApplicationStatus;
import com._projects.registration.repository.core.CandidateApplicationRepository;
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

@Service
@RequiredArgsConstructor
public class AppealService {
    private final CandidateApplicationRepository applicationRepo;
    private final AppealRepository appealRepo;
    private final UploadedDocumentRepository documentRepo;
    private static final Logger logger = LoggerFactory.getLogger(AppealService.class);
    private final AuditLogService auditLogService;

    @Transactional
    public AppealResponseDTO submitAppeal(Long userId, String reason, Long stepId, java.util.List<Long> documentIds) {
        return submitAppeal(userId, reason, stepId, documentIds, null);
    }

    @Transactional
    public AppealResponseDTO submitAppeal(Long userId, String reason, Long stepId, java.util.List<Long> documentIds, User user) {
        CandidateApplication app = applicationRepo.findByUserId(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found"));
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
            List<com._projects.registration.model.core.UploadedDocument> docs = documentRepo.findByApplicationUserId(userId);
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
        // TODO: lier les documents si besoin (selon le modèle)
        appealRepo.save(appeal);
        // logger.debug("Appeal submitted for application {} by user {}", app.getId(), userId); // Audit: log en debug si besoin
        return toDTO(appeal);
    }

    @Transactional
    public AppealResponseDTO respondToAppeal(Long applicationId, String response, boolean approved) {
        return respondToAppeal(applicationId, response, approved, null);
    }

    @Transactional
    public AppealResponseDTO respondToAppeal(Long applicationId, String response, boolean approved, User user) {
        CandidateApplication app = applicationRepo.findById(applicationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found"));
        Appeal appeal = app.getAppeals().stream().filter(a -> !a.isResolved()).findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "No pending appeal to respond to"));
        appeal.setResponse(response);
        appeal.setResponseDate(LocalDateTime.now());
        appeal.setResolved(true);
        appeal.setApproved(approved);
        if (approved) {
            app.setApplicationStatus(ApplicationStatus.ACCEPTED);
        } else {
            app.setApplicationStatus(ApplicationStatus.REJECTED);
        }
        appealRepo.save(appeal);
        applicationRepo.save(app);
        logger.info("Appeal {} responded for application {}: approved={}", appeal.getId(), app.getId(), approved);
        // Audit log
        try {
            AuditLogRequestDTO logDto = new AuditLogRequestDTO();
            logDto.setUserId(user != null ? user.getId() : app.getUser().getId());
            logDto.setUserRole(user != null ? user.getRole().name() : app.getUser().getRole().name());
            logDto.setActionType(ActionType.APPEAL);
            logDto.setTarget("Appeal");
            logDto.setTargetId(appeal.getId());
            logDto.setSuccess(true);
            logDto.setDetails("Appeal response processed: approved=" + approved);
            auditLogService.log(logDto);
        } catch (Exception e) {
            System.err.println("Erreur lors du logging d'audit (réponse recours): " + e.getMessage());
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