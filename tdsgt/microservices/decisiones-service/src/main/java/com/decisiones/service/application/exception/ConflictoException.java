package com.decisiones.service.application.exception;

/**
 * El recurso ya existe o entra en conflicto con el estado actual → 409
 * Conflict.
 */
public class ConflictoException extends RuntimeException {
    public ConflictoException(String message) {
        super(message);
    }
}