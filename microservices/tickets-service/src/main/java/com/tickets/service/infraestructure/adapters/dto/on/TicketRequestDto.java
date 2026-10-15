package com.tickets.service.infraestructure.adapters.dto.on;

public record TicketRequestDto(
        String titulo,
        String descripcion,
        Integer urgencia) {
}
