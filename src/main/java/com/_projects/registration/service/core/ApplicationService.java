package com._projects.registration.service.core;

import com._projects.registration.dto.core.ApplicationResponseDTO;
import com._projects.registration.model.core.Application;
import com._projects.registration.model.core.enums.ApplicationStatus;

import java.util.List;

/**
 * Interface de service pour la gestion des candidatures
 */
public interface ApplicationService {

    /**
     * Soumet une candidature
     * @param userId ID de l'utilisateur
     * @throws com._projects.registration.exceptions.ApiException si la candidature n'est pas prête ou déjà soumise
     */
    void submitApplication(Long userId);

    /**
     * Soumet une candidature avec sélection des majors
     * @param applicationId ID de la candidature
     * @param primaryMajorId ID de la major principale
     * @param secondaryMajorId ID de la major secondaire (optionnel)
     * @throws com._projects.registration.exceptions.ApiException si la candidature n'est pas prête ou déjà soumise
     */
    void submitApplication(Long applicationId, Long primaryMajorId, Long secondaryMajorId);

    /**
     * Vérifie si une candidature est prête pour la soumission
     * @param userId ID de l'utilisateur
     * @return true si la candidature est prête
     */
    boolean isReadyForSubmission(Long userId);

    /**
     * Remet une candidature au statut IN_PROGRESS (admin uniquement)
     * @param userId ID de l'utilisateur
     */
    void revertToInProgress(Long userId);

    /**
     * Remet toutes les étapes d'une candidature au statut IN_PROGRESS (admin uniquement)
     * @param userId ID de l'utilisateur
     */
    void resetAllStepsToInProgress(Long userId);

    /**
     * Récupère toutes les candidatures par statut
     * @param status Le statut à filtrer
     * @return Liste des candidatures
     */
    List<ApplicationResponseDTO> getAllByStatus(ApplicationStatus status);

    /**
     * Récupère toutes les candidatures
     * @return Liste de toutes les candidatures
     */
    List<ApplicationResponseDTO> getAll();

    /**
     * Récupère une candidature par son ID
     * @param id ID de la candidature
     * @return La candidature ou null si non trouvée
     */
    ApplicationResponseDTO getById(Long id);

    /**
     * Récupère les candidatures d'un candidat
     * @param userId ID de l'utilisateur candidat
     * @return Liste des candidatures du candidat
     */
    List<ApplicationResponseDTO> getApplicationsByCandidate(Long userId);

    /**
     * Récupère les candidatures assignées à un agent
     * @param agentId ID de l'agent
     * @return Liste des candidatures assignées
     */
    List<ApplicationResponseDTO> getApplicationsByAgent(Long agentId);

    /**
     * Assigne un agent à une candidature
     * @param applicationId ID de la candidature
     * @param agentId ID de l'agent
     */
    void assignAgentToApplication(Long applicationId, Long agentId);

    /**
     * Réassigne un agent à une candidature
     * @param applicationId ID de la candidature
     * @param newAgentId ID du nouvel agent
     */
    void reassignAgentToApplication(Long applicationId, Long newAgentId);

    /**
     * Crée et soumet une nouvelle candidature
     * @param userId ID de l'utilisateur
     * @param sessionId ID de la session
     * @return La candidature créée
     */
    ApplicationResponseDTO createApplication(Long userId, Long sessionId);


    /**
     * Sauvegarde une candidature
     * @param application La candidature à sauvegarder
     * @return La candidature sauvegardée
     */
    Application save(Application application);

    /**
     * Récupère une candidature par utilisateur et session
     * @param userId ID de l'utilisateur
     * @param sessionId ID de la session
     * @return La candidature ou null si non trouvée
     */
    ApplicationResponseDTO getApplicationByUserAndSession(Long userId, Long sessionId);

    /**
     * Récupère la première candidature d'un utilisateur (entité)
     * @param userId ID de l'utilisateur
     * @return La première candidature ou null
     */
    Application getFirstApplicationEntityByUserId(Long userId);

    /**
     * Supprime une candidature par son ID
     * @param id ID de la candidature à supprimer
     */
    void deleteById(Long id);

    /**
     * Valide une candidature (passage au statut APPROVED)
     * @param applicationId ID de la candidature
     * @param agentId ID de l'agent qui valide
     */
    void validateApplication(Long applicationId, Long agentId);

    /**
     * Rejette une candidature (passage au statut REJECTED)
     * @param applicationId ID de la candidature
     * @param agentId ID de l'agent qui rejette
     * @param reason Raison du rejet
     */
    void rejectApplication(Long applicationId, Long agentId, String reason);

    /**
     * Marque une candidature comme payée (passage au statut PAID)
     * @param applicationId ID de la candidature
     */
    void markAsPaid(Long applicationId);
}