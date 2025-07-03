package com._projects.registration.mapper.audit;

import com._projects.registration.dto.audit.AuditLogRequestDTO;
import com._projects.registration.dto.audit.AuditLogResponseDTO;
import com._projects.registration.model.audit.AuditLog;
import com._projects.registration.repository.security.UserRepository;

import java.time.LocalDateTime;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class AuditLogMapper {

    @Autowired
    private UserRepository userRepository;

    public AuditLog toEntity(AuditLogRequestDTO dto) {
        AuditLog log = new AuditLog();
        log.setUserId(dto.getUserId());
        log.setUserRole(dto.getUserRole());
        log.setActionType(dto.getActionType());
        log.setTarget(dto.getTarget());
        log.setTargetId(dto.getTargetId());
        log.setSuccess(dto.getSuccess());
        log.setDetails(dto.getDetails());
        log.setTimestamp(LocalDateTime.now());
        return log;
    }

    public AuditLogResponseDTO toResponseDto(AuditLog log) {
        AuditLogResponseDTO dto = new AuditLogResponseDTO();
        dto.setId(log.getId());
        dto.setTimestamp(log.getTimestamp());
        dto.setActionType(log.getActionType());
        dto.setTarget(log.getTarget());
        dto.setTargetId(log.getTargetId());
        dto.setSuccess(log.getSuccess());
        dto.setDetails(log.getDetails());

        // Récupérer les infos utilisateur
        if (log.getUserId() != null) {
            userRepository.findById(log.getUserId()).ifPresent(user -> {
                dto.setUserFirstName(user.getFirstName());
                dto.setUserLastName(user.getLastName());
                dto.setUserRole(user.getRole().name());
            });
        }
        return dto;
    }
} 