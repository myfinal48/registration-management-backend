package com._projects.registration.model.core;

import com._projects.registration.model.core.enums.DocumentStatus;
import com._projects.registration.model.core.enums.DocumentType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import com.fasterxml.jackson.annotation.JsonBackReference;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UploadedDocument {
    
    public UploadedDocument(DocumentType type, String fileName, String filePath, 
                           String mimeType, long size, Application application) {
        this.type = type;
        this.fileName = fileName;
        this.filePath = filePath;
        this.mimeType = mimeType;
        this.size = size;
        this.application = application;
        this.uploadedAt = LocalDateTime.now();
        this.status = DocumentStatus.PENDING; // Garantir le statut PENDING
        this.valid = false;
    }
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    private DocumentType type;

    private String fileName;
    private String filePath;
    private String mimeType;
    private long size;

    private LocalDateTime uploadedAt = LocalDateTime.now();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DocumentStatus status = DocumentStatus.PENDING;

    @ManyToOne(optional = false)
    @JsonBackReference("application-documents")
    private Application application;

    private String label; // For higher diplomas (e.g. Master, Bachelor, etc.)

    @Column(nullable = false)
    private Boolean valid = false;

    private LocalDateTime validatedAt;
    private String validationComment;
}