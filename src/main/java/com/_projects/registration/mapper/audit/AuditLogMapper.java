package com._projects.registration.mapper.audit;

import com._projects.registration.dto.audit.AuditLogRequestDTO;
import com._projects.registration.model.audit.AuditLog;

import java.time.LocalDateTime;

import org.springframework.stereotype.Component;

@Component
public class AuditLogMapper {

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
} 