package com._projects.registration.repository.core;

import com._projects.registration.model.core.DossierCandidat;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface DossierCandidatRepository extends JpaRepository<DossierCandidat, Long> {
    Optional<DossierCandidat> findByUtilisateurId(Long userId);
}
