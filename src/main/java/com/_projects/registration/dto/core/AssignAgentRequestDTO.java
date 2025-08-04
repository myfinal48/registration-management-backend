package com._projects.registration.dto.core;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AssignAgentRequestDTO {
    @NotNull(message = "Agent ID is required")
    private Long agentId;
} 