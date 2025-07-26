package com._projects.registration.model.core.enums;

/**
 * Status des étapes du processus d'inscription.
 * 
 * - NOT_STARTED: Étape non encore commencée
 * - IN_PROGRESS: Étape en cours de saisie/modification
 * - VALIDATED: Étape validée par un agent/admin
 * - REJECTED: Étape rejetée par un agent/admin
 * - APPEAL: Étape en recours suite à un rejet
 */
/**
 * Status des étapes du processus d'inscription.
 * 
 * - NOT_STARTED: Étape non encore commencée
 * - IN_PROGRESS: Étape en cours de saisie/modification
 * - SUBMITTED: Étape soumise pour validation
 * - VALIDATED: Étape validée par un agent/admin
 * - REJECTED: Étape rejetée par un agent/admin
 * - APPEAL: Étape en recours suite à un rejet
 */
public enum StepStatus {
    NOT_STARTED, IN_PROGRESS, SUBMITTED, VALIDATED, REJECTED, APPEAL
}


