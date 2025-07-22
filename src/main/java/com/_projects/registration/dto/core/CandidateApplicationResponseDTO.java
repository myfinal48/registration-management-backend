package com._projects.registration.dto.core;

import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class CandidateApplicationResponseDTO {
    private Long id;
    private Long userId;
    private Long assignedAgentId;
    private Long sessionId;
    private String applicationStatus;
    private LocalDateTime submissionDate;
    private Long primaryMajorId;
    private Long secondaryMajorId;
    private List<Long> stepIds;
    private List<Long> appealIds;
} 