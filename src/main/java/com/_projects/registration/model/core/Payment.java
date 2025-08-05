package com._projects.registration.model.core;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import com.fasterxml.jackson.annotation.JsonBackReference;
import com._projects.registration.model.core.enums.PaymentStatus;
import org.hibernate.annotations.CreationTimestamp;
import java.time.LocalDateTime;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Payment {
    @Id
    @GeneratedValue
    private Long id;

    @ManyToOne
    @JsonBackReference
    private Application application;

    @ManyToOne
    @JoinColumn(name = "session_id")
    private Session session;

    private String stripeSessionId;
    private String stripePaymentIntentId;
    private Long amount;
    private String currency;
    
    @Enumerated(EnumType.STRING)
    private PaymentStatus status = PaymentStatus.PENDING;
    
    @CreationTimestamp
    private LocalDateTime createdDate;
    private LocalDateTime paidDate;
    private LocalDateTime cancelledDate;
}