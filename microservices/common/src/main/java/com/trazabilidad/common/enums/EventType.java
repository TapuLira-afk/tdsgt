package com.trazabilidad.common.enums;

import java.util.Locale;
import java.util.Optional;

/**
 * Tipos de evento publicados en Kafka.
 * No hay CHECK en BD porque vive en outbox_event.event_type (VARCHAR libre),
 * pero centralizarlos aquí evita strings mágicos por el código.
 */
public enum EventType {

    TICKET_CREADO("Ticket creado"),
    TICKET_CLASIFICADO("Ticket clasificado por la IA"),
    TICKET_PROCESADO("Ticket procesado"),
    TICKET_ERROR("Ticket en error"),
    TICKET_ACTUALIZADO_MANUAL("Ticket actualizado manualmente"),
    TICKET_CORREGIDO("Ticket corregido");

    private final String descripcion;

    EventType(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public boolean esDeCreacion() {
        return this == TICKET_CREADO;
    }

    public boolean esDeProcesamiento() {
        return this == TICKET_CLASIFICADO || this == TICKET_PROCESADO;
    }

    public boolean esDeError() {
        return this == TICKET_ERROR;
    }

    public static Optional<EventType> fromString(String valor) {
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