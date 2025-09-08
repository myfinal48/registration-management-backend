package com._projects.registration.mapper.core;

import com._projects.registration.dto.core.ApplicationResponseDTO;
import com._projects.registration.dto.core.StepStatusDTO;
import com._projects.registration.dto.core.StepRegistrationDTO;
import com._projects.registration.dto.core.DocumentDTO;
import com._projects.registration.dto.core.MajorDTO;
import com._projects.registration.dto.user.UserDTO;
import com._projects.registration.model.core.Application;
import com._projects.registration.model.core.StepRegistration;
import com._projects.registration.model.core.UploadedDocument;
import com._projects.registration.model.core.Major;
import com._projects.registration.model.security.User;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Mapper for Application entities
 */
@Component
public class ApplicationMapper {

    /**
     * Converts an Application entity to a response DTO
     * @param application The entity to convert
     * @return The response DTO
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

        if (application.getSteps() != null) {
            dto.setSteps(application.getSteps().stream()
                .map(this::toStepStatusDTO)
                .collect(Collectors.toList()));
        }

        return dto;
    }

    private StepStatusDTO toStepStatusDTO(StepRegistration step) {
        if (step == null) {
            return null;
        }
        StepStatusDTO dto = new StepStatusDTO();
        dto.setId(step.getId());
        dto.setStepNumber(step.getStepNumber());
        dto.setStatus(step.getStatus().name());
        dto.setLastModifiedDate(step.getLastModifiedDate());
        return dto;
    }

    /**
     * Converts a list of Application entities to a list of ApplicationResponseDTOs
     * @param applications The list of Application entities to convert
     * @return The list of ApplicationResponseDTOs
     */
    public List<ApplicationResponseDTO> toResponseDTOList(List<Application> applications) {
        if (applications == null) {
            return java.util.Collections.emptyList();
        }
        
        return applications.stream()
            .map(this::toResponseDTO)
            .toList();
    }

    /**
     * Converts a User entity to a UserDTO
     * @param user The User entity to convert
     * @return The UserDTO
     */
    public UserDTO toUserDTO(User user) {
        if (user == null) {
            return null;
        }
        UserDTO dto = new UserDTO();
        dto.setId(user.getId());
        dto.setEmail(user.getEmail());
        dto.setFirstName(user.getFirstName());
        dto.setLastName(user.getLastName());
        dto.setRole(user.getRole());
        return dto;
    }

    /**
     * Converts a list of StepRegistration entities to a list of StepRegistrationDTOs
     * @param steps The list of StepRegistration entities to convert
     * @return The list of StepRegistrationDTOs
     */
    public List<StepRegistrationDTO> toStepRegistrationDTOList(List<StepRegistration> steps) {
        if (steps == null) {
            return Collections.emptyList();
        }
        return steps.stream()
            .map(this::toStepRegistrationDTO)
            .collect(Collectors.toList());
    }

    private StepRegistrationDTO toStepRegistrationDTO(StepRegistration step) {
        if (step == null) {
            return null;
        }
        StepRegistrationDTO dto = new StepRegistrationDTO();
        dto.setId(step.getId());
        dto.setStepNumber(step.getStepNumber());
        dto.setStatus(step.getStatus());
        dto.setLastModifiedDate(step.getLastModifiedDate());
        dto.setVersion(step.getVersion());
        
        try {
            dto.setDataObject(step.getDataObject());
        } catch (java.io.IOException e) {
            dto.setDataObject(new java.util.HashMap<>());
        }
        
        dto.setApplicationId(step.getApplication() != null ? step.getApplication().getId() : null);
        return dto;
    }

    /**
     * Converts a list of UploadedDocument entities to a list of DocumentDTOs
     * @param documents The list of UploadedDocument entities to convert
     * @return The list of DocumentDTOs
     */
    public List<DocumentDTO> toDocumentDTOList(List<UploadedDocument> documents) {
        if (documents == null) {
            return Collections.emptyList();
        }
        return documents.stream()
            .map(this::toDocumentDTO)
            .collect(Collectors.toList());
    }

    private DocumentDTO toDocumentDTO(UploadedDocument document) {
        if (document == null) {
            return null;
        }
        DocumentDTO dto = new DocumentDTO();
        dto.setId(document.getId());
        dto.setFileName(document.getFileName());
        dto.setDocumentType(document.getType());
        dto.setFilePath(document.getFilePath());
        dto.setMimeType(document.getMimeType());
        dto.setSize(document.getSize());
        dto.setUploadedAt(document.getUploadedAt());
        dto.setStatus(document.getStatus());
        dto.setLabel(document.getLabel());
        dto.setValid(document.getValid());
        dto.setValidatedAt(document.getValidatedAt());
        dto.setValidationComment(document.getValidationComment());
        return dto;
    }

    /**
     * Converts a Major entity to a MajorDTO
     * @param major The Major entity to convert
     * @return The MajorDTO
     */
    public MajorDTO toMajorDTO(Major major) {
        if (major == null) {
            return null;
        }
        MajorDTO dto = new MajorDTO();
        dto.setId(major.getId());
        dto.setName(major.getName());
        dto.setCode(major.getCode());
        dto.setDescription(major.getDescription());
        dto.setActive(major.isActive());
        return dto;
    }
}