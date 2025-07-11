package com._projects.registration.dto.core;

import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class CandidateApplicationResponseDTO {
    private Long id;
    private Long userId;
    private String userEmail;
    private String applicationStatus;
    private LocalDateTime submissionDate;
    private MajorDTO primaryMajor;
    private MajorDTO secondaryMajor;
    private List<StepStatusDTO> steps;
} 