package com._projects.registration.mapper.core;

import com._projects.registration.dto.core.ApplicationResponseDTO;
import com._projects.registration.model.core.Application;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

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
        
        // Conversion des listes d'entités en listes d'IDs
        dto.setStepIds(application.getSteps() != null ? 
            application.getSteps().stream()
                .map(step -> step.getId())
                .collect(Collectors.toList()) : null);
        
        dto.setAppealIds(application.getAppeals() != null ? 
            application.getAppeals().stream()
                .map(appeal -> appeal.getId())
                .collect(Collectors.toList()) : null);

        return dto;
    }

    /**
     * Convertit une liste d'entités Application en liste de DTOs
     * @param applications La liste d'entités à convertir
     * @return La liste de DTOs
     */
    public List<ApplicationResponseDTO> toResponseDTOList(List<Application> applications) {
        if (applications == null) {
            return null;
        }
        
        return applications.stream()
            .map(this::toResponseDTO)
            .collect(Collectors.toList());
    }
}