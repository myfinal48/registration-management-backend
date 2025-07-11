package com._projects.registration.dto.core;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class Step5DTO {
    private boolean documentsUploaded;
    private boolean documentsValidated;
    private boolean paymentCompleted;
    private String additionalComments;
    
    @NotNull(message = "Terms acceptance is required")
    private boolean termsAccepted;
} 