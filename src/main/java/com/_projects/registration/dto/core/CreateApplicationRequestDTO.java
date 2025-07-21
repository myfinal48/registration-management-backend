package com._projects.registration.dto.core;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CreateApplicationRequestDTO {
    @NotNull(message = "Session ID is required")
    private Long sessionId;

    @NotNull(message = "User ID is required")
    private Long userId;

    private Long majorId; // optionnel
    private java.util.List<Long> stepIds; // optionnel
    // Additional fields can be added here if needed for application creation
} 