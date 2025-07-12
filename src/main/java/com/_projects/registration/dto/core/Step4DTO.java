package com._projects.registration.dto.core;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class Step4DTO {
    @NotNull(message = "Primary major is required")
    private Long primaryMajorId;
    
    @NotNull(message = "Secondary major is required")
    private Long secondaryMajorId;
    
    @NotBlank(message = "Motivation letter is required")
    @Size(min = 50, max = 1000, message = "Motivation letter must be between 50 and 1000 characters")
    private String motivation;
}