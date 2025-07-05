package com._projects.registration.dto.audit;

import com._projects.registration.model.audit.ActionType;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AuditLogFilterDTO {
    private Long userId;
    private String userRole;
    private ActionType actionType;
    private Boolean success;
    private LocalDateTime from;
    private LocalDateTime to;
} 