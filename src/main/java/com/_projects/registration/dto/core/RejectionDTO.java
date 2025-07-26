package com._projects.registration.dto.core;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class RejectionDTO {

    @NotBlank(message = "La raison du rejet ne peut pas être vide")
    private String reason;
}
