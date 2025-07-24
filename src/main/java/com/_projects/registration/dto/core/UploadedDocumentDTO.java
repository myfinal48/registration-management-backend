package com._projects.registration.dto.core;

import com._projects.registration.model.core.enums.DocumentStatus;
import com._projects.registration.model.core.enums.DocumentType;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UploadedDocumentDTO {
    private Long id;
    private DocumentType type;
    private String fileName;
    private String mimeType;
    private long size;
    private LocalDateTime uploadedAt;
    private DocumentStatus status;
    private String label;
    private Boolean valid;
    private LocalDateTime validatedAt;
    private String validationComment;
    private Long applicationId;
}