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
    private Long primaryMajorId;
    private Long secondaryMajorId;
    private boolean appealRequested = false;
    private String appealReason;
    private java.time.LocalDateTime appealDate;
    private String appealResponse;
    private java.time.LocalDateTime appealResponseDate;
    private boolean appealResolved = false;
    private String primaryMajor;
    private String secondaryMajor;
}
