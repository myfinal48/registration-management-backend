package com._projects.registration.dto.core;

import com._projects.registration.model.core.enums.StepStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class StepValidationRequestDTO {

    @NotNull(message = "Status cannot be null")
    private StepStatus status;

    private String comment;
}
