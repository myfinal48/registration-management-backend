package com._projects.registration.mapper.core;

import com._projects.registration.dto.core.StepRegistrationDTO;
import com._projects.registration.model.core.StepRegistration;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Mapper for the conversion between StepRegistration and StepRegistrationDTO
 * Centralizes the conversion logic to maintain consistency
 * 
 * @author Registration Management System
 * @version 1.0
 * @since 1.0
 */
@Component
@Slf4j
public class StepRegistrationMapper {

    /**
     * Converts a StepRegistration entity to a StepRegistrationDTO
     * 
     * @param entity The StepRegistration entity to convert
     * @return The corresponding StepRegistrationDTO or null if the entity is null
     */
    public StepRegistrationDTO toDto(StepRegistration entity) {
        if (entity == null) {
            return null;
        }
        
        StepRegistrationDTO dto = new StepRegistrationDTO();
        dto.setId(entity.getId());
        dto.setStepNumber(entity.getStepNumber());
        dto.setStatus(entity.getStatus());
        dto.setLastModifiedDate(entity.getLastModifiedDate());
        dto.setVersion(entity.getVersion());
        
        try {
            dto.setDataObject(entity.getDataObject());
        } catch (IOException e) {
            log.error("Error converting JSON data for step {} : {}", 
                     entity.getId(), e.getMessage());
            dto.setDataObject(null);
        }
        
        if (entity.getApplication() != null) {
            dto.setApplicationId(entity.getApplication().getId());
        }
        
        return dto;
    }

    /**
     * Converts a list of StepRegistration entities to a list of StepRegistrationDTOs
     * 
     * @param entities The list of StepRegistration entities to convert
     * @return The list of StepRegistrationDTOs corresponding
     */
    public List<StepRegistrationDTO> toDtos(List<StepRegistration> entities) {
        if (entities == null) {
            return null;
        }
        
        return entities.stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }
}