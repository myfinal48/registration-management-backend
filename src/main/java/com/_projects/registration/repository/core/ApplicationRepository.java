package com._projects.registration.repository.core;

import com._projects.registration.model.core.CandidateApplication;
import com._projects.registration.model.core.enums.ApplicationStatus;
import com._projects.registration.model.security.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository pour la gestion des candidatures
 */
@Repository
public interface ApplicationRepository extends JpaRepository<CandidateApplication, Long> {
    
    /**
     * Trouve toutes les candidatures d'un utilisateur
     * @param userId ID de l'utilisateur
     * @return Liste des candidatures
     */
    List<CandidateApplication> findAllByUserId(Long userId);
    
    /**
     * Trouve les candidatures par statut
     * @param status Le statut à rechercher
     * @return Liste des candidatures avec ce statut
     */
    List<CandidateApplication> findByApplicationStatus(ApplicationStatus status);
    
    /**
     * Compte le nombre de candidatures assignées à un agent
     * @param agent L'agent
     * @return Le nombre de candidatures assignées
     */
    long countByAssignedAgent(User agent);
    
    /**
     * Trouve une candidature par utilisateur et session
     * @param userId ID de l'utilisateur
     * @param sessionId ID de la session
     * @return La candidature si trouvée
     */
    Optional<CandidateApplication> findByUserIdAndSessionId(Long userId, Long sessionId);
    
    /**
     * Trouve les candidatures assignées à un agent
     * @param agent L'agent
     * @return Liste des candidatures assignées
     */
    List<CandidateApplication> findByAssignedAgent(User agent);
    
    /**
     * Trouve les candidatures par statut et agent assigné
     * @param status Le statut
     * @param agent L'agent
     * @return Liste des candidatures
     */
    List<CandidateApplication> findByApplicationStatusAndAssignedAgent(ApplicationStatus status, User agent);
    
    /**
     * Vérifie si un utilisateur a déjà une candidature pour une session donnée
     * @param userId ID de l'utilisateur
     * @param sessionId ID de la session
     * @return true si une candidature existe
     */
    boolean existsByUserIdAndSessionId(Long userId, Long sessionId);
    
    /**
     * Trouve les candidatures soumises non assignées
     * @return Liste des candidatures soumises sans agent assigné
     */
    @Query("SELECT ca FROM CandidateApplication ca WHERE ca.applicationStatus = :status AND ca.assignedAgent IS NULL")
    List<CandidateApplication> findUnassignedApplicationsByStatus(@Param("status") ApplicationStatus status);
}
