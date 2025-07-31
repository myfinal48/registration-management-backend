package com._projects.registration.mapper.core;

import com._projects.registration.dto.core.ApplicationResponseDTO;
import com._projects.registration.model.core.Application;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Mapper pour les entités Application
 */
@Component
public class ApplicationMapper {

    /**
     * Convertit une entité Application en DTO de réponse
     * @param application L'entité à convertir
     * @return Le DTO de réponse
     */
    public ApplicationResponseDTO toResponseDTO(Application application) {
        if (application == null) {
            return null;
        }

        ApplicationResponseDTO dto = new ApplicationResponseDTO();
        dto.setId(application.getId());
        dto.setUserId(application.getUser() != null ? application.getUser().getId() : null);
        dto.setAssignedAgentId(application.getAssignedAgent() != null ? application.getAssignedAgent().getId() : null);
        dto.setSessionId(application.getSession() != null ? application.getSession().getId() : null);
        dto.setApplicationStatus(application.getApplicationStatus() != null ? application.getApplicationStatus().name() : null);
        dto.setSubmissionDate(application.getSubmissionDate());
        dto.setPrimaryMajorId(application.getPrimaryMajor() != null ? application.getPrimaryMajor().getId() : null);
        dto.setSecondaryMajorId(application.getSecondaryMajor() != null ? application.getSecondaryMajor().getId() : null);
        
        dto.setStepIds(getStepIds(application));

        return dto;
    }

    private List<Long> getStepIds(Application application) {
        if (application.getSteps() == null) {
            return null;
        }

        List<Long> stepIds = new java.util.ArrayList<>();
        for (int stepNumber = 1; stepNumber <= 4; stepNumber++) {
            final int currentStep = stepNumber;
            Long stepId = application.getSteps().stream()
                .filter(step -> step.getStepNumber() == currentStep)
                .map(step -> step.getId())
                .findFirst()
                .orElse(null);
            
            if (stepId != null) {
                stepIds.add(stepId);
            } else if (stepNumber == 4) {
                stepIds.add(-1L); // ID virtuel pour l'étape 4
            }
        }
        return stepIds;
    }

    /**
     * Convertit une liste d'entités Application en liste de DTOs
     * @param applications La liste d'entités à convertir
     * @return La liste de DTOs
     */
    public List<ApplicationResponseDTO> toResponseDTOList(List<Application> applications) {
        if (applications == null) {
            return java.util.Collections.emptyList();
        }
        
        return applications.stream()
            .map(this::toResponseDTO)
            .toList();
    }
}