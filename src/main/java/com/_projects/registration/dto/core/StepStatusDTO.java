package com._projects.registration.dto.core;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class StepStatusDTO {
    private Long id;
    private int stepNumber;
    private String status;
    private LocalDateTime lastModifiedDate;
} 