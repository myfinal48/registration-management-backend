package com._projects.registration.model.core;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import com.fasterxml.jackson.annotation.JsonBackReference;
import java.time.LocalDateTime;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Appeal {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "application_id")
    @JsonBackReference
    private CandidateApplication application;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "step_id")
    private StepRegistration step;

    @Column(nullable = false, length = 500)
    private String reason;

    private LocalDateTime appealDate;
    private String response;
    private LocalDateTime responseDate;
    private boolean resolved = false;
    private boolean approved;

    @ManyToMany
    @JoinTable(
        name = "appeal_documents",
        joinColumns = @JoinColumn(name = "appeal_id"),
        inverseJoinColumns = @JoinColumn(name = "document_id")
    )
    private java.util.List<UploadedDocument> documents = new java.util.ArrayList<>();
} 