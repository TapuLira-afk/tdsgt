package com.decisiones.service.infrastructure.adapter.dto.on;

import java.math.BigDecimal;
import java.util.UUID;

import com.trazabilidad.common.enums.EstadoTicket;

public record DecisionRequestDto(
        UUID eventId,
        String eventType,
        String occurredAt,
        Long ticketId,
        String codigo,
        String tituloDescripcion,
        String categoria,
        Integer urgencia,
        BigDecimal probabilidad,
        EstadoTicket estado,
        String decisionId,
        Long version) {

}
