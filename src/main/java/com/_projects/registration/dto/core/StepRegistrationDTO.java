package com._projects.registration.dto.core;

import com._projects.registration.model.core.enums.StepStatus;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class StepRegistrationDTO {
    private Long id;
    private int stepNumber;
    private StepStatus status;
    private LocalDateTime lastModifiedDate;
    private Long version;
    private Map<String, Object> dataObject;
    private Long applicationId;
    private String validationComment;
}