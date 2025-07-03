package com._projects.registration.model.core;

import com._projects.registration.model.core.enums.StatutEtapeInscription;
import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Data
@NoArgsConstructor
public class EtapeInscription {
    @Id
    @GeneratedValue
    private Long id;
    private int numeroEtape;
    @Enumerated(EnumType.STRING) private StatutEtapeInscription statut;
    private LocalDateTime dateDerniereModification;

    @Lob private String donnees;

    @ManyToOne private DossierCandidat dossierCandidat;

    public EtapeInscription(int numero, DossierCandidat dossier) {
        this.numeroEtape = numero;
        this.dossierCandidat = dossier;
        this.statut = StatutEtapeInscription.EN_COURS;
        this.dateDerniereModification = LocalDateTime.now();
    }
}
