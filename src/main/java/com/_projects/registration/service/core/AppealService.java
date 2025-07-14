package com._projects.registration.service.core;

import com._projects.registration.model.core.CandidateApplication;
import com._projects.registration.model.core.enums.ApplicationStatus;
import com._projects.registration.repository.core.CandidateApplicationRepository;
import com._projects.registration.repository.core.AppealRepository;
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
import com._projects.registration.service.audit.AuditLogService;
import com._projects.registration.dto.audit.AuditLogRequestDTO;
import com._projects.registration.model.audit.ActionType;
import com._projects.registration.model.security.User;

@Service
@RequiredArgsConstructor
public class AppealService {
    private final CandidateApplicationRepository applicationRepo;
    private final AppealRepository appealRepo;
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
        if (app.getApplicationStatus() != ApplicationStatus.REJECTED) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Appeal is only allowed for rejected applications");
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
        appealRepo.save(appeal);
        logger.info("Appeal submitted for application {} by user {}", app.getId(), userId);
        // Audit log
        try {
            AuditLogRequestDTO logDto = new AuditLogRequestDTO();
            logDto.setUserId(user != null ? user.getId() : userId);
            logDto.setUserRole(user != null ? user.getRole().name() : app.getUser().getRole().name());
            logDto.setActionType(ActionType.APPEAL);
            logDto.setTarget("Appeal");
            logDto.setTargetId(appeal.getId());
            logDto.setSuccess(true);
            logDto.setDetails("Appeal submitted");
            auditLogService.log(logDto);
        } catch (Exception e) {
            System.err.println("Erreur lors du logging d'audit (soumission recours): " + e.getMessage());
        }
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