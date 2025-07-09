package com._projects.registration.service.core;

import com._projects.registration.model.core.CandidateApplication;
import com._projects.registration.model.core.StepRegistration;
import com._projects.registration.model.core.UploadedDocument;
import com._projects.registration.model.core.enums.ApplicationStatus;
import com._projects.registration.model.core.enums.DocumentStatus;
import com._projects.registration.model.core.enums.StepStatus;
import com._projects.registration.repository.core.CandidateApplicationRepository;
import com._projects.registration.repository.core.StepRegistrationRepository;
import com._projects.registration.repository.core.UploadedDocumentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import com._projects.registration.exceptions.ApiException;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;
import java.util.List;
import com._projects.registration.dto.core.CandidateApplicationResponseDTO;
import com._projects.registration.dto.core.MajorDTO;
import com._projects.registration.dto.core.StepStatusDTO;

@Service
@RequiredArgsConstructor
@Slf4j
public class ApplicationFinalizationService {
    private final CandidateApplicationRepository applicationRepo;
    private final StepRegistrationRepository stepRepo;
    private final UploadedDocumentRepository documentRepo;

    public void submitApplication(Long userId) {
        CandidateApplication app = applicationRepo.findByUserId(userId)
                .orElseThrow(() -> new ApiException("Candidate not found", HttpStatus.NOT_FOUND, null));
        if (app.getApplicationStatus() == ApplicationStatus.SUBMITTED) {
            throw new ApiException("The application has already been submitted.", HttpStatus.CONFLICT, null);
        }
        boolean allStepsValid = stepRepo.findByApplicationId(app.getId())
                .stream().allMatch(s -> s.getStatus() == StepStatus.VALIDATED);
        boolean allDocsValid = documentRepo.findByApplicationUserId(userId)
                .stream().allMatch(d -> d.getStatus() == DocumentStatus.APPROVED);
        if (!allStepsValid || !allDocsValid) {
            throw new ApiException("Cannot submit: steps or documents not validated", HttpStatus.BAD_REQUEST, null);
        }
        app.setApplicationStatus(ApplicationStatus.SUBMITTED);
        app.setSubmissionDate(LocalDateTime.now());
        applicationRepo.save(app);
        log.info("Application submitted for userId {}", userId);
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
            step.setStatus(StepStatus.IN_PROGRESS);
            step.setLastModifiedDate(LocalDateTime.now());
        }
        stepRepo.saveAll(steps);

        log.info("All steps reset to IN_PROGRESS for userId {}", userId);
    }

    public java.util.List<CandidateApplicationResponseDTO> getAll() {
        return applicationRepo.findAll().stream().map(this::toDTO).toList();
    }

    public java.util.List<CandidateApplicationResponseDTO> getAllByStatus(String status) {
        com._projects.registration.model.core.enums.ApplicationStatus appStatus = com._projects.registration.model.core.enums.ApplicationStatus.valueOf(status);
        return applicationRepo.findByApplicationStatus(appStatus).stream().map(this::toDTO).toList();
    }

    public CandidateApplicationResponseDTO getById(Long id) {
        return applicationRepo.findById(id).map(this::toDTO).orElseThrow(() -> new RuntimeException("Application not found"));
    }

    private CandidateApplicationResponseDTO toDTO(CandidateApplication app) {
        CandidateApplicationResponseDTO dto = new CandidateApplicationResponseDTO();
        dto.setId(app.getId());
        dto.setUserId(app.getUser() != null ? app.getUser().getId() : null);
        dto.setUserEmail(app.getUser() != null ? app.getUser().getEmail() : null);
        dto.setApplicationStatus(app.getApplicationStatus().name());
        dto.setSubmissionDate(app.getSubmissionDate());
        if (app.getPrimaryMajor() != null) {
            MajorDTO majorDTO = new MajorDTO();
            majorDTO.setId(app.getPrimaryMajor().getId());
            majorDTO.setName(app.getPrimaryMajor().getName());
            majorDTO.setCode(app.getPrimaryMajor().getCode());
            majorDTO.setDescription(app.getPrimaryMajor().getDescription());
            dto.setPrimaryMajor(majorDTO);
        }
        if (app.getSecondaryMajor() != null) {
            MajorDTO majorDTO = new MajorDTO();
            majorDTO.setId(app.getSecondaryMajor().getId());
            majorDTO.setName(app.getSecondaryMajor().getName());
            majorDTO.setCode(app.getSecondaryMajor().getCode());
            majorDTO.setDescription(app.getSecondaryMajor().getDescription());
            dto.setSecondaryMajor(majorDTO);
        }
        if (app.getSteps() != null) {
            dto.setSteps(app.getSteps().stream().map(s -> {
                StepStatusDTO sDto = new StepStatusDTO();
                sDto.setStepNumber(s.getStepNumber());
                sDto.setStatus(s.getStatus() != null ? s.getStatus().name() : null);
                sDto.setLastModifiedDate(s.getLastModifiedDate());
                return sDto;
            }).toList());
        }
        return dto;
    }
} 