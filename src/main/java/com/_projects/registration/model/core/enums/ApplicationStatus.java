package com._projects.registration.model.core.enums;

/**
 * Statuts d'une candidature dans l'ordre chronologique du processus
 */
public enum ApplicationStatus {
    /**
     * Candidature en cours de création/modification par le candidat
     */
    IN_PROGRESS,
    
    /**
     * Candidature soumise par le candidat, en attente de traitement
     */
    SUBMITTED,
    
    /**
     * Candidature rejetée par l'agent/admin
     */
    REJECTED,
    
    /**
     * Candidature approuvée par l'agent/admin
     */
    APPROVED,
    
    /**
     * Candidature payée par le candidat
     */
    PAID
}