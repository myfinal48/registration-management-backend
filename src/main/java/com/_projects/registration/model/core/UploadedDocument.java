package com._projects.registration.model.core;

import com._projects.registration.model.core.enums.DocumentStatus;
import com._projects.registration.model.core.enums.DocumentType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UploadedDocument {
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
    private DocumentStatus status = DocumentStatus.EN_ATTENTE;

    @ManyToOne(optional = false)
    private CandidateApplication application;

    private String label; // For higher diplomas (e.g. Master, Bachelor, etc.)

    @Column(nullable = false)
    private Boolean valid = false;

    private LocalDateTime validatedAt;
    private String validationComment;
}