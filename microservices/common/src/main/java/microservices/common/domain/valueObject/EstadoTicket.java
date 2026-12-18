package microservices.common.domain.valueObject;

import java.util.Locale;
import java.util.Optional;

public enum EstadoTicket {

    PENDIENTE("Pendiente de clasificación"),
    PROCESADO("Procesado correctamente"),
    ERROR("Error en el procesamiento"),
    ELIMINADO("Eliminado lógicamente");

    private final String descripcion;

    EstadoTicket(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getDescripcion() {
        return descripcion;
    }

    /**
     * Estados en los que el ticket ya no va a cambiar por el flujo normal
     * de clasificación (consumidor de tickets.service).
     * ELIMINADO se considera final: no debe volver a procesarse.
     */
    public boolean esFinal() {
        return this == PROCESADO || this == ERROR || this == ELIMINADO;
    }

    public boolean esPendiente() {
        return this == PENDIENTE;
    }

    public boolean esEliminado() {
        return this == ELIMINADO;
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