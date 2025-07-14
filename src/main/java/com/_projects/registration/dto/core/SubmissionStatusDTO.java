package com._projects.registration.dto.core;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SubmissionStatusDTO {
    private boolean allStepsValidated;
    private boolean allDocsApproved;
    private boolean paymentCompleted;
    private boolean readyForSubmission;
    private String message;
}