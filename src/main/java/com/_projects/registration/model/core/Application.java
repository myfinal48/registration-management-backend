package com._projects.registration.model.core;

import com._projects.registration.model.core.enums.ApplicationStatus;
import jakarta.persistence.*;
import lombok.Data;
import com._projects.registration.model.security.User;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(indexes = {
    @Index(name = "idx_application_user", columnList = "user_id"),
    @Index(name = "idx_application_session", columnList = "session_id")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Application {
    @Id
    @GeneratedValue
    private Long id;
    @OneToOne
    private User user;
    @Enumerated(EnumType.STRING)
    private ApplicationStatus applicationStatus = ApplicationStatus.IN_PROGRESS;
    private LocalDateTime submissionDate;
    @OneToMany(mappedBy = "application", cascade = CascadeType.ALL)
        @JsonManagedReference("application-steps")
    private List<StepRegistration> steps = new ArrayList<>();
    @ManyToOne
    @JoinColumn(name = "primary_major_id")
    private Major primaryMajor;
    @ManyToOne
    @JoinColumn(name = "secondary_major_id")
    private Major secondaryMajor;
    @OneToMany(mappedBy = "application", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonManagedReference("application-appeals")
    private List<Appeal> appeals = new ArrayList<>();

    @OneToMany(mappedBy = "application", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonManagedReference("application-documents")
    private List<UploadedDocument> documents = new ArrayList<>();
    @ManyToOne
    @JoinColumn(name = "session_id")
    private Session session;

    @ManyToOne
    @JoinColumn(name = "assigned_agent_id")
    private User assignedAgent;
    private String rejectionReason;
    
    @OneToMany(mappedBy = "application")
    @JsonManagedReference(value = "application-payments")
    private List<Payment> payments = new ArrayList<>();
}
