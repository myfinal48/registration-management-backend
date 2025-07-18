package com._projects.registration.dto.core;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ApplicationSubmissionResponseDTO {
    private boolean readyForSubmission;
    private List<StepInfoDTO> steps;
    private List<DocumentInfoDTO> documents;
    private List<MajorInfoDTO> majors;
    private List<String> missing;
    private String message;
} 