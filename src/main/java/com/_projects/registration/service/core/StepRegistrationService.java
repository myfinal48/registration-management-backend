package com._projects.registration.service.core;

import com._projects.registration.dto.core.RegistrationFormDTO;
import com._projects.registration.dto.core.StepRegistrationDTO;
import com._projects.registration.dto.core.SubmissionStatusDTO;
import com._projects.registration.dto.core.Step1DTO;
import com._projects.registration.dto.core.Step2DTO;
import com._projects.registration.dto.core.Step3DTO;
import com._projects.registration.model.core.Application;
import com._projects.registration.model.core.StepRegistration;
import com._projects.registration.model.core.enums.StepStatus;

import java.util.List;
import java.util.Map;

import com._projects.registration.dto.core.ApplicationSubmissionResponseDTO;

/**
 * Service de gestion des étapes d'inscription.
 * 
 * Gère le flow complet des 5 étapes :
 * - Étape 1: Informations personnelles
 * - Étape 2: Informations de contact/adresse  
 * - Étape 3: Informations académiques/éducation
 * - Étape 4: Documents uploadés (liés automatiquement)
 * - Étape 5: Choix de filières
 * 
 * Roles autorisés par défaut :
 * - CANDIDATE: Toutes les opérations sur ses propres étapes
 * - AGENT: Validation/rejet des étapes qu'il supervise
 * - ADMIN: Toutes les opérations
 */
public interface StepRegistrationService {
    // ============ SAVE/UPDATE OPERATIONS ============
    
    /**
     * @deprecated Utiliser les méthodes typées par étape pour une meilleure sécurité de type
     */
    @Deprecated
    StepRegistration saveOrUpdateStep(Long userId, int stepNumber, Map<String, Object> data, Long agentId);
    
    /**
     * @deprecated Utiliser les méthodes typées par étape pour une meilleure sécurité de type
     */
    @Deprecated
    StepRegistration updateStep(Long userId, int stepNumber, Map<String, Object> data);
    
    // Méthodes typées par étape (recommandées)
    StepRegistration saveOrUpdateStep1(Long userId, Step1DTO dto, Long agentId);
    StepRegistration saveOrUpdateStep2(Long userId, Step2DTO dto, Long agentId);
    StepRegistration saveOrUpdateStep3(Long userId, Step3DTO dto, Long agentId);
    
    StepRegistration updateStep1(Long userId, Step1DTO dto);
    StepRegistration updateStep2(Long userId, Step2DTO dto);
    StepRegistration updateStep3(Long userId, Step3DTO dto);
    
    // ============ SUBMISSION AND VALIDATION ============ 

    /**
     * Soumet une étape pour validation (CANDIDATE).
     */
    StepRegistration submitStep(Long userId, int stepNumber);

    /**
     * Valide une étape (AGENT/ADMIN).
     */
    StepRegistration validateStep(Long userId, int stepNumber, Long agentId);

    /**
     * Rejette une étape avec une raison (AGENT/ADMIN).
     */
    StepRegistration rejectStep(Long userId, int stepNumber, String reason, Long agentId);
    
    /**
     * Valide ou rejette une étape (AGENT/ADMIN uniquement)
     */
    // StepRegistration validateStep(Long userId, int stepNumber, StepStatus status, String comment, User validator);
    
    /**
     * Met une étape en recours (CANDIDATE uniquement après rejet)
     */
    StepRegistration appealStep(Long userId, int stepNumber, String appealComment);
    

    
    // ============ QUERY OPERATIONS ============
    
    /**
     * Récupère une étape par utilisateur et numéro
     */
    StepRegistration getStepByUserAndNumber(Long userId, int stepNumber);
    
    /**
     * Vérifie si toutes les étapes sont validées
     */
    boolean checkAllStepsValidated(Long userId);
    
    /**
     * Récupère la progression des 5 étapes
     */
    List<StepStatus> getProgress(Long userId);
    
    /**
     * Calcule le pourcentage de progression (0-100%)
     */
    double getProgressPercentage(Long userId);
    
    /**
     * Récupère toutes les étapes validées
     */
    List<StepRegistrationDTO> getAllValidatedStepsByUserId(Long userId);
    
    // ============ BUSINESS LOGIC ============
    
    /**
     * Vérifie si une étape peut être modifiée
     */
    boolean canModifyStep(Long userId, int stepNumber);
    
    /**
     * Vérifie si la candidature est prête pour soumission
     */
    boolean isReadyForSubmission(Long userId);
    
    /**
     * Soumet la candidature finale
     */
    ApplicationSubmissionResponseDTO submitApplication(Long userId);
    
    /**
     * Récupère le statut de soumission
     */
    SubmissionStatusDTO getSubmissionStatus(Long userId);
    
    /**
     * Récupère la candidature par utilisateur
     */
    Application getApplicationByUserId(Long userId);
    
    // ============ DEPRECATED METHODS ============
    
    /**
     * @deprecated Cette méthode sera supprimée dans une version future
     */
    @Deprecated
    void saveCompleteForm(Long userId, RegistrationFormDTO form);
}
