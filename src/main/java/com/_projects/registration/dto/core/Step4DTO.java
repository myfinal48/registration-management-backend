package com._projects.registration.dto.core;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class Step4DTO {
    @NotNull
    private Long primaryMajorId;
    @NotNull
    private Long secondaryMajorId;
} 