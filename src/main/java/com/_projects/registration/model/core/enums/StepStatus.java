package com._projects.registration.model.core.enums;

/**
 * Status of the steps of the registration process.
 * 
 * - IN_PROGRESS: Step in progress
 * - SUBMITTED: Step submitted for validation
 * - VALIDATED: Step validated by an agent/admin
 * - REJECTED: Step rejected by an agent/admin
 */
public enum StepStatus {
    IN_PROGRESS, VALIDATED, REJECTED
}


