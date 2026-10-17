package com.tickets.service.model.valueObject;

import java.util.Locale;
import java.util.Optional;

/**
 * Origen del cambio registrado en ticket_historial.
 * Coincide con el CHECK de la tabla:
 * CHECK (origen IN ('CREACION', 'DECISION', 'MANUAL'))
 */
public enum OrigenCambio {

    CREACION("Alta inicial del ticket"),
    DECISION("Cambio aplicado automáticamente por la IA"),
    MANUAL("Cambio aplicado manualmente por un usuario o admin");

    private final String descripcion;

    OrigenCambio(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getDescripcion() {
        return descripcion;
    }

    /**
     * true si el cambio fue provocado por un proceso automático (creación o
     * decisión IA).
     */
    public boolean esAutomatico() {
        return this == CREACION || this == DECISION;
    }

    /** true si el cambio lo hizo una persona. */
    public boolean esManual() {
        return this == MANUAL;
    }

    public static Optional<OrigenCambio> fromString(String valor) {
        if (valor == null || valor.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(valueOf(valor.trim().toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}