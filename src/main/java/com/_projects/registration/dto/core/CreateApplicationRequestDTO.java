package com._projects.registration.dto.core;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CreateApplicationRequestDTO {
    @NotNull(message = "Session ID is required")
    private Long sessionId;

    @NotNull(message = "User ID is required")
    private Long userId;

    @NotNull(message = "Major ID is required")
    private Long majorId;

    @NotNull(message = "Step IDs are required")
    private java.util.List<Long> stepIds;
    
    // Additional fields can be added here if needed for application creation
} 