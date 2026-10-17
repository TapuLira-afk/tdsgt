package com.tickets.service.model.valueObject;

import java.util.Locale;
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
     * Devuelve Optional.empty() si el valor es nulo, vacío o no coincide.
     */
    public static Optional<EstadoTicket> fromString(String valor) {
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