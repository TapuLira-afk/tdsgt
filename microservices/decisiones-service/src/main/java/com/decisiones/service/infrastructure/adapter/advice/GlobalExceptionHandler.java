package com.decisiones.service.infrastructure.adapter.advice;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.support.WebExchangeBindException;

import com.decisiones.service.application.exception.ConflictoException;
import com.decisiones.service.application.exception.ValidacionException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Traduce los errores de la API REST a un JSON uniforme.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /** Validación del DTO (@NotNull, @AssertTrue...) → 400. */
    @ExceptionHandler(WebExchangeBindException.class)
    public ResponseEntity<Map<String, Object>> manejarValidacion(WebExchangeBindException ex) {
        Map<String, String> detalles = new LinkedHashMap<>();
        for (FieldError error : ex.getFieldErrors()) {
            detalles.put(error.getField(), error.getDefaultMessage());
        }
        return construir(HttpStatus.BAD_REQUEST, "Error de validación", detalles);
    }

    /** Invariantes de negocio (validarCoherencia, validarContraDecision) → 400. */
    @ExceptionHandler(ValidacionException.class)
    public ResponseEntity<Map<String, Object>> manejarValidacionDominio(ValidacionException ex) {
        log.warn("Validación de negocio fallida: {}", ex.getMessage());
        return construir(HttpStatus.BAD_REQUEST, ex.getMessage(), Map.of());
    }

    /** Duplicados (empleado ya emitió feedback) → 409. */
    @ExceptionHandler(ConflictoException.class)
    public ResponseEntity<Map<String, Object>> manejarConflicto(ConflictoException ex) {
        log.warn("Conflicto: {}", ex.getMessage());
        return construir(HttpStatus.CONFLICT, ex.getMessage(), Map.of());
    }

    /** Argumentos inválidos (decisión inexistente, etc.) → 400. */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> manejarArgumento(IllegalArgumentException ex) {
        return construir(HttpStatus.BAD_REQUEST, ex.getMessage(), Map.of());
    }

    /** Cualquier otro error → 500. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> manejarGenerico(Exception ex) {
        log.error("Error inesperado", ex);
        return construir(HttpStatus.INTERNAL_SERVER_ERROR,
                "Error inesperado: " + ex.getMessage(), Map.of());
    }

    private ResponseEntity<Map<String, Object>> construir(HttpStatus status, String mensaje,
            Map<String, String> detalles) {
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("timestamp", Instant.now().toString());
        cuerpo.put("status", status.value());
        cuerpo.put("message", mensaje);
        cuerpo.put("details", detalles);
        return ResponseEntity.status(status).body(cuerpo);
    }
}