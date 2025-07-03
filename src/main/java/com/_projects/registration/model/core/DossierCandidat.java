package com._projects.registration.model.core;

import com._projects.registration.model.core.enums.StatutDossier;
import jakarta.persistence.*;
import lombok.Data;
import java.util.UUID;
import com._projects.registration.model.security.User;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Data
public class DossierCandidat {
    @Id
    @GeneratedValue
    private Long id;
    @OneToOne
    private User utilisateur;
    @Enumerated(EnumType.STRING) private StatutDossier statutGlobal = StatutDossier.EN_COURS;
    private LocalDateTime dateSoumission;
    @OneToMany(mappedBy = "dossierCandidat", cascade = CascadeType.ALL)
    private List<EtapeInscription> etapes = new ArrayList<>();
}
