package com._projects.registration.dto.core;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class RespondToAppealRequestDTO {
    @NotBlank
    @Size(min = 2, max = 500)
    private String response;
    private boolean approved;
} 