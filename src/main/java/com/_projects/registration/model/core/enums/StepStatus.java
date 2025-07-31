package com._projects.registration.model.core.enums;

/**
 * Status des étapes du processus d'inscription.
 * 
 * - IN_PROGRESS: Étape en cours de saisie/modification
 * - SUBMITTED: Étape soumise pour validation
 * - VALIDATED: Étape validée par un agent/admin
 * - REJECTED: Étape rejetée par un agent/admin
 */
public enum StepStatus {
    IN_PROGRESS, VALIDATED, REJECTED
}


