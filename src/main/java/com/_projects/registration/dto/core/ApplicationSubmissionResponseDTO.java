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
    private List<Long> stepIds;
    private List<Long> documentIds;
    private List<Long> majorIds;
    private List<String> missing;
    private String message;
} 