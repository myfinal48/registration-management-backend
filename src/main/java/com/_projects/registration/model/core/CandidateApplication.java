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
import com._projects.registration.model.core.Appeal;
import com._projects.registration.model.core.Major;
import com._projects.registration.model.core.Session;

@Entity
@Table(indexes = {
    @Index(name = "idx_application_user", columnList = "user_id"),
    @Index(name = "idx_application_session", columnList = "session_id")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CandidateApplication {
    @Id
    @GeneratedValue
    private Long id;
    @OneToOne
    private User user;
    @Enumerated(EnumType.STRING)
    private ApplicationStatus applicationStatus = ApplicationStatus.IN_PROGRESS;
    private LocalDateTime submissionDate;
    @OneToMany(mappedBy = "application", cascade = CascadeType.ALL)
    @JsonManagedReference
    private List<StepRegistration> steps = new ArrayList<>();
    @ManyToOne
    @JoinColumn(name = "primary_major_id")
    private Major primaryMajor;
    @ManyToOne
    @JoinColumn(name = "secondary_major_id")
    private Major secondaryMajor;
    @OneToMany(mappedBy = "application", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonManagedReference
    private List<Appeal> appeals = new ArrayList<>();
    @ManyToOne
    @JoinColumn(name = "session_id")
    private Session session;

    @ManyToOne
    @JoinColumn(name = "assigned_agent_id")
    private User assignedAgent;
    
    @OneToMany(mappedBy = "application")
    @JsonManagedReference(value = "application-payments")
    private List<Payment> payments = new ArrayList<>();
}
