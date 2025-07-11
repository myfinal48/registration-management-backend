package com._projects.registration.dto.core;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CreateApplicationRequestDTO {
    @NotNull(message = "Session ID is required")
    private Long sessionId;
    
    // Additional fields can be added here if needed for application creation
} 