package com._projects.registration.model.core.enums;

/**
 * Status of an application in the order of the process
 */
public enum ApplicationStatus {
    /**
     * Application in progress
     */
    IN_PROGRESS,
    
    /**
     * Application submitted by the candidate, pending processing
     */
    SUBMITTED,
    
    /**
     * Application rejected by the agent/admin
     */
    REJECTED,
    
    /**
     * Application approved by the agent/admin
     */
    APPROVED,
    
    /**
     * Application paid by the candidate
     */
    PAID
}