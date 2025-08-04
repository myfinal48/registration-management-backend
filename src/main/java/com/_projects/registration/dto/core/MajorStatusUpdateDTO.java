package com._projects.registration.dto.core;

import lombok.Getter;
import lombok.Setter;
import jakarta.validation.constraints.NotNull;

@Getter
@Setter
public class MajorStatusUpdateDTO {
    @NotNull
    private Boolean isActive;
} 