package com._projects.registration.exceptions;

public class StepModificationNotAllowedException extends RuntimeException {
    public StepModificationNotAllowedException(String message) {
        super(message);
    }
    
    public StepModificationNotAllowedException(String message, Throwable cause) {
        super(message, cause);
    }
}