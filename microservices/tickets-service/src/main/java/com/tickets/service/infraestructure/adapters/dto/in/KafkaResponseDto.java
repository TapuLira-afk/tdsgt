package com.tickets.service.infraestructure.adapters.dto.in;

import java.math.BigDecimal;
import java.util.UUID;

import com.trazabilidad.common.enums.EstadoTicket;

public record KafkaResponseDto(
                UUID eventId, // ← idempotencia (processed_events)
                String eventType, // ← TICKET_CREADO / CLASIFICADO / ...
                String occurredAt, // ← cuándo pasó de verdad
                Long ticketId, // ← aggregate_id
                String codigo, // ← útil para logs/notificaciones
                String tituloDescripcion, // ← contexto
                String categoria,
                Integer urgencia,
                BigDecimal probabilidad,
                EstadoTicket estado, // ← tipado
                String decisionId,
                Long version) {
}
