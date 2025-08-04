package com._projects.registration.dto.core;

import com._projects.registration.model.core.enums.ApplicationStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ApplicationValidationRequestDTO {

    @NotNull(message = "Status cannot be null")
    private ApplicationStatus status;

    private String comment;
}
