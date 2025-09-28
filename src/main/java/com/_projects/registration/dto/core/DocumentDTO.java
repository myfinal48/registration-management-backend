package com._projects.registration.dto.core;

import com._projects.registration.model.core.enums.DocumentStatus;
import com._projects.registration.model.core.enums.DocumentType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DocumentDTO {
    private Long id;
    private DocumentType documentType;
    private String fileName;
    private String filePath;
    private String mimeType;
    private long size;
    private LocalDateTime uploadedAt;
    private DocumentStatus status;
    private String label;
    private Boolean valid;
    private LocalDateTime validatedAt;
    private String validationComment;
}
