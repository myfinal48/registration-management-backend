package com._projects.registration.model.core;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.time.LocalDateTime;

@Entity
@Table(name = "registration_fees")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RegistrationFee {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false)
    private Long amount; // Amount in cents
    
    @Column(nullable = false)
    private String currency = "eur";
    
    @Column(nullable = false)
    private String description;
    
    @Column(nullable = false)
    private Boolean active = true;
    
    @Column(nullable = false)
    private LocalDateTime createdDate = LocalDateTime.now();
    
    private LocalDateTime updatedDate;
    
    private Long createdBy; // Admin user ID
}