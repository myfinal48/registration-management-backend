package com._projects.registration.dto.core;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class SubmitAppealRequestDTO {
    @NotBlank
    @Size(min = 5, max = 500)
    private String reason;

    private java.util.List<Long> documentIds;

    private Long stepId;
} 