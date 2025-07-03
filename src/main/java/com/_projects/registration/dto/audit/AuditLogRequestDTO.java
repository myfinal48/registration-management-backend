package com._projects.registration.dto.audit;

import com._projects.registration.model.audit.ActionType;
import lombok.Data;

@Data
public class AuditLogRequestDTO {
    private Long userId;
    private String userRole;
    private ActionType actionType;
    private String target;
    private Long targetId;
    private Boolean success;
    private String details;
} 