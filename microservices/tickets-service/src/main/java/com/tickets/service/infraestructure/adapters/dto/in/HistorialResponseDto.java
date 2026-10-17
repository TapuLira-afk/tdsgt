package com.tickets.service.infraestructure.adapters.dto.in;

import java.time.Instant;

import com.tickets.service.model.valueObject.EstadoTicket;
import com.tickets.service.model.valueObject.OrigenCambio;

public record HistorialResponseDto(
        Long id,
        EstadoTicket estadoAnterior,
        EstadoTicket estadoNuevo,
        String categoriaAnterior,
        String categoriaNueva,
        Integer urgenciaAnterior,
        Integer urgenciaNueva,
        OrigenCambio origen,
        Instant fechaCambio) {
}
