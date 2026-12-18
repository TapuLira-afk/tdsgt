package com.tickets.service.model.valueObject;

import java.util.Locale;
import java.util.Optional;

/**
 * Estado de un evento en la tabla outbox_event.
 * Coincide con el CHECK de la tabla:
 * CHECK (status IN ('PENDIENTE', 'PUBLICADO', 'ERROR'))
 */
public enum OutboxStatus {

    PENDIENTE("Pendiente de publicar en Kafka"),
    PUBLICADO("Publicado correctamente"),
    ERROR("Error al publicar");

    private final String descripcion;

    OutboxStatus(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getDescripcion() {
        return descripcion;
    }

    /** true si el evento todavía no se ha publicado y puede (o debe) intentarse. */
    public boolean esPendiente() {
        return this == PENDIENTE;
    }

    /** true si el evento ya se publicó con éxito. */
    public boolean esPublicado() {
        return this == PUBLICADO;
    }

    /**
     * true si el evento falló al publicar y requiere intervención o reintento
     * manual.
     */
    public boolean esError() {
        return this == ERROR;
    }

    /**
     * true si el evento está en un estado terminal (publicado o error definitivo).
     */
    public boolean esFinal() {
        return this == PUBLICADO || this == ERROR;
    }

    public static Optional<OutboxStatus> fromString(String valor) {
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