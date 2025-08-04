package com._projects.registration.dto.core;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class RejectionDTO {

    @NotBlank(message = "Reason cannot be blank")
    private String reason;
}
