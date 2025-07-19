package com._projects.registration.model.core;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonIgnore;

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
    
    @Column(name = "receive_amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal receivedAmount = BigDecimal.ZERO;
    
    @Column(name = "nombre_dossiers", nullable = false)
    private Integer applicationCount = 0;
    
    @Column(name = "montant_attendu", nullable = false, precision = 15, scale = 2)
    private BigDecimal expectedAmount = BigDecimal.ZERO;
    
    @Column(name = "taux_rejet", nullable = false, precision = 5, scale = 4)
    private BigDecimal rejectionRate = BigDecimal.ZERO;
    
    @Column(nullable = false)
    private LocalDateTime calculatedDate = LocalDateTime.now();
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sessionId", insertable = false, updatable = false)
    @JsonIgnore
    private Session session;
    
    @OneToMany(fetch = FetchType.LAZY)
    @JoinColumn(name = "session_id", referencedColumnName = "sessionId", insertable = false, updatable = false)
    @JsonIgnore
    private List<CandidateApplication> applications;
}