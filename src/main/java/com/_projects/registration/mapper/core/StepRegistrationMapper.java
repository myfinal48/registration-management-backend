package com._projects.registration.mapper.core;

import com._projects.registration.dto.core.StepRegistrationDTO;
import com._projects.registration.model.core.StepRegistration;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Mapper pour la conversion entre StepRegistration et StepRegistrationDTO
 * Centralise la logique de conversion pour maintenir la cohérence
 * 
 * @author Registration Management System
 * @version 1.0
 * @since 1.0
 */
@Component
@Slf4j
public class StepRegistrationMapper {

    /**
     * Convertit une entité StepRegistration en DTO
     * 
     * @param entity L'entité StepRegistration à convertir
     * @return Le DTO correspondant ou null si l'entité est null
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
        
        // Gestion sécurisée de la conversion des données JSON
        try {
            dto.setDataObject(entity.getDataObject());
        } catch (IOException e) {
            log.error("Erreur lors de la conversion des données JSON pour l'étape {} : {}", 
                     entity.getId(), e.getMessage());
            dto.setDataObject(null);
        }
        
        // Inclusion de l'ID de l'application si disponible
        if (entity.getApplication() != null) {
            dto.setApplicationId(entity.getApplication().getId());
        }
        
        return dto;
    }

    /**
     * Convertit une liste d'entités StepRegistration en liste de DTOs
     * 
     * @param entities La liste d'entités à convertir
     * @return La liste de DTOs correspondante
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