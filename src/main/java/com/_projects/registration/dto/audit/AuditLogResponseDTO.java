package com._projects.registration.dto.audit;

import com._projects.registration.model.audit.ActionType;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AuditLogResponseDTO {
    private Long id;
    private Long userId;
    private String userFirstName;
    private String userLastName;
    private String userRole;
    private LocalDateTime timestamp;
    private ActionType actionType;
    private String target;
    private Long targetId;
    private Boolean success;
    private String details;
} 