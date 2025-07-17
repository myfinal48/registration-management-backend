package com._projects.registration.model.core;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import com.fasterxml.jackson.annotation.JsonBackReference;
import java.time.LocalDateTime;

@Entity
@Table(indexes = {
    @Index(name = "idx_payment_session", columnList = "session_id"),
    @Index(name = "idx_payment_application", columnList = "application_id")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
public class
Payment {
    @Id
    @GeneratedValue
    private Long id;
    
    @ManyToOne
    @JsonBackReference(value = "application-payments")
    private CandidateApplication application;
    
    @ManyToOne
    @JoinColumn(name = "session_id")
    private Session session;
    
    private String stripeSessionId;
    private String stripePaymentIntentId;
    private Long amount;
    private String currency;
    private String status; 
    private LocalDateTime createdDate;
    private LocalDateTime paidDate;
}