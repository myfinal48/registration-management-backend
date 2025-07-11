package com._projects.registration.dto.core;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class AppealAdminResponseDTO {
    private Long id;
    private Long applicationId;
    private Long stepId;
    private String reason;
    private LocalDateTime appealDate;
    private String response;
    private LocalDateTime responseDate;
    private boolean resolved;
    private boolean approved;
} 