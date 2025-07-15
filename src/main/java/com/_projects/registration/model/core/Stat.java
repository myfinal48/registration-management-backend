package com._projects.registration.model.core;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "stats")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Stat {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false)
    private Long sessionId;
    
    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal receiveAmount = BigDecimal.ZERO;
    
    @Column(nullable = false)
    private Integer nombreDossiers = 0;
    
    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal montantAttendu = BigDecimal.ZERO;
    
    @Column(nullable = false, precision = 5, scale = 4)
    private BigDecimal tauxRejet = BigDecimal.ZERO;
    
    @Column(nullable = false)
    private LocalDateTime calculatedDate = LocalDateTime.now();
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sessionId", insertable = false, updatable = false)
    private Session session;
}