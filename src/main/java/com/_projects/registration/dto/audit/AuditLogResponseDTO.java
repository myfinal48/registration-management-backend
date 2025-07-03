package com._projects.registration.dto.audit;

import com._projects.registration.model.audit.ActionType;
import lombok.Data;
import java.time.LocalDateTime;

@Data
public class AuditLogResponseDTO {
    private Long id;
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