package com.tickets.service.infraestructure.adapters.dto.in;

import java.math.BigDecimal;
import java.time.Instant;

public record TicketResponseDto(
                Long id,
                String codigo,
                String titulo,
                String descripcion,
                String categoria,
                Integer urgencia,
                BigDecimal probabilidad,
                String estado,
                String decisionId,
                Instant fechaCreacion,
                Instant fechaActualizacion,
                Instant fechaProcesado,
                Long version) {
}
