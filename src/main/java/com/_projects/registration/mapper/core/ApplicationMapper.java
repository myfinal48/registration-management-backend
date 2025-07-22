package com._projects.registration.mapper.core;

import com._projects.registration.dto.core.CandidateApplicationResponseDTO;
import com._projects.registration.model.core.CandidateApplication;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Mapper pour les entités CandidateApplication
 */
@Component
public class ApplicationMapper {

    /**
     * Convertit une entité CandidateApplication en DTO de réponse
     * @param application L'entité à convertir
     * @return Le DTO de réponse
     */
    public CandidateApplicationResponseDTO toResponseDTO(CandidateApplication application) {
        if (application == null) {
            return null;
        }

        CandidateApplicationResponseDTO dto = new CandidateApplicationResponseDTO();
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
     * Convertit une liste d'entités CandidateApplication en liste de DTOs
     * @param applications La liste d'entités à convertir
     * @return La liste de DTOs
     */
    public List<CandidateApplicationResponseDTO> toResponseDTOList(List<CandidateApplication> applications) {
        if (applications == null) {
            return null;
        }
        
        return applications.stream()
            .map(this::toResponseDTO)
            .collect(Collectors.toList());
    }
}