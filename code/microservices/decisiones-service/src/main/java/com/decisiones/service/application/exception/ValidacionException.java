package com.decisiones.service.application.exception;

/**
 * El request no cumple las invariantes de negocio → 400 Bad Request.
 */
public class ValidacionException extends RuntimeException {
    public ValidacionException(String message) {
        super(message);
    }
}
