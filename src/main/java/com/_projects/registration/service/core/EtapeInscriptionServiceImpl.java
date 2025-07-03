package com._projects.registration.service.core;

import com._projects.registration.dto.core.FormulaireInscriptionDTO;
import com._projects.registration.model.core.DossierCandidat;
import com._projects.registration.model.core.EtapeInscription;
import com._projects.registration.model.core.enums.StatutEtapeInscription;
import com._projects.registration.repository.core.DossierCandidatRepository;
import com._projects.registration.repository.core.EtapeInscriptionRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import com._projects.registration.exceptions.EtapeInscriptionException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class EtapeInscriptionServiceImpl implements EtapeInscriptionService {
    private final EtapeInscriptionRepository etapeRepo;
    private final DossierCandidatRepository dossierRepo;
    private final ObjectMapper objectMapper;

    @Override
    public void enregistrerEtape(Long userId, int numero, Map<String, Object> donnees) {
        DossierCandidat dossier = dossierRepo.findByUtilisateurId(userId).orElseThrow();
        EtapeInscription etape = etapeRepo.findByDossierCandidatAndNumeroEtape(dossier, numero)
                .orElse(new EtapeInscription(numero, dossier));
        etape.setStatut(StatutEtapeInscription.EN_COURS);
        etape.setDateDerniereModification(LocalDateTime.now());
        try {
            etape.setDonnees(objectMapper.writeValueAsString(donnees));
        } catch (JsonProcessingException e) {
            throw new EtapeInscriptionException("Erreur de sérialisation JSON", e);
        }
        etapeRepo.save(etape);
    }

    @SuppressWarnings("unchecked")
    @Override
    public void enregistrerFormulaireComplet(Long userId, FormulaireInscriptionDTO formulaire) {
        enregistrerEtape(userId, 1, objectMapper.convertValue(formulaire.getInfosPersonnelles(), Map.class));
        enregistrerEtape(userId, 2, objectMapper.convertValue(formulaire.getCoordonnees(), Map.class));
        enregistrerEtape(userId, 3, objectMapper.convertValue(formulaire.getFormation(), Map.class));
        enregistrerEtape(userId, 4, objectMapper.convertValue(formulaire.getChoixFilieres(), Map.class));
        enregistrerEtape(userId, 5, objectMapper.convertValue(formulaire.getDocuments(), Map.class));
    }

    @Override
    public void saveOrUpdateStep(Long userId, int numeroEtape, Map<String, Object> donnees) {
        DossierCandidat dossier = dossierRepo.findByUtilisateurId(userId).orElseThrow();
        EtapeInscription etape = etapeRepo.findByDossierCandidatAndNumeroEtape(dossier, numeroEtape)
                .orElse(new EtapeInscription(numeroEtape, dossier));
        etape.setStatut(StatutEtapeInscription.EN_COURS);
        etape.setDateDerniereModification(LocalDateTime.now());
        try {
            etape.setDonnees(objectMapper.writeValueAsString(donnees));
        } catch (JsonProcessingException e) {
            throw new EtapeInscriptionException("Erreur de sérialisation JSON", e);
        }
        etapeRepo.save(etape);
    }

    @Override
    public EtapeInscription getStepByUserAndNumero(Long userId, int numeroEtape) {
        DossierCandidat dossier = dossierRepo.findByUtilisateurId(userId).orElseThrow();
        return etapeRepo.findByDossierCandidatAndNumeroEtape(dossier, numeroEtape).orElse(null);
    }

    @Override
    public boolean checkAllStepsValidated(Long userId) {
        DossierCandidat dossier = dossierRepo.findByUtilisateurId(userId).orElseThrow();
        List<EtapeInscription> etapes = etapeRepo.findByDossierCandidatId(dossier.getId());
        return etapes.stream().allMatch(e -> e.getStatut() == StatutEtapeInscription.VALIDEE);
    }

    @Override
    public List<StatutEtapeInscription> getProgression(Long userId) {
        DossierCandidat dossier = dossierRepo.findByUtilisateurId(userId).orElseThrow();
        List<EtapeInscription> etapes = etapeRepo.findByDossierCandidatId(dossier.getId());
        return etapes.stream().map(EtapeInscription::getStatut).toList();
    }
}
