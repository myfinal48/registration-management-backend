package com._projects.registration.service.core;

import com._projects.registration.dto.core.FormulaireInscriptionDTO;
import com._projects.registration.model.core.EtapeInscription;
import com._projects.registration.model.core.enums.StatutEtapeInscription;
import java.util.List;
import java.util.Map;

public interface EtapeInscriptionService {
    void enregistrerEtape(Long userId, int numero, Map<String, Object> donnees);
    void enregistrerFormulaireComplet(Long userId, FormulaireInscriptionDTO formulaire);
    void saveOrUpdateStep(Long userId, int numeroEtape, Map<String, Object> donnees);
    EtapeInscription getStepByUserAndNumero(Long userId, int numeroEtape);
    boolean checkAllStepsValidated(Long userId);
    List<StatutEtapeInscription> getProgression(Long userId);
}
