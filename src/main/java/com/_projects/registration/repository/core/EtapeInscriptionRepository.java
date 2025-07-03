package com._projects.registration.repository.core;

import com._projects.registration.model.core.DossierCandidat;
import com._projects.registration.model.core.EtapeInscription;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EtapeInscriptionRepository extends JpaRepository<EtapeInscription, Long> {
    Optional<EtapeInscription> findByDossierCandidatAndNumeroEtape(DossierCandidat dossierCandidat, int numeroEtape);
    List<EtapeInscription> findByDossierCandidatId(Long dossierCandidatId);
}