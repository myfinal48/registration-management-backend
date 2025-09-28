package com._projects.registration.mapper.core;

import com._projects.registration.dto.core.StepRegistrationDTO;
import com._projects.registration.model.core.StepRegistration;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

@Component
@Slf4j
public class StepRegistrationMapper {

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
    
    public List<StepRegistrationDTO> toDtos(List<StepRegistration> entities) {
        if (entities == null) {
            return null;
        }
        
        return entities.stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }
}