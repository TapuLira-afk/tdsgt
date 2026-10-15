package com.tickets.service.model.valueObject;

import java.util.Optional;

public enum EstadoTicket {

    PENDIENTE("Pendiente de clasificación"),
    PROCESADO("Procesado correctamente"),
    ERROR("Error en el procesamiento");

    private final String descripcion;

    EstadoTicket(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public boolean esFinal() {
        return this == PROCESADO || this == ERROR;
    }

    public boolean esPendiente() {
        return this == PENDIENTE;
    }

    /**
     * Convierte un String a enum ignorando mayúsculas/minúsculas y espacios.
     * Útil al leer desde la BD, Kafka o JSON poco fiable.
     */
    public static Optional<EstadoTicket> fromString(String valor) {
        if (valor == null) return Optional.empty();
        try {
            return Optional.of(valueOf(valor.trim().toUpperCase()));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}