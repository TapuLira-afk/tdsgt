package com.tickets.service.infraestructure.adapters.dto.in;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import com.tickets.service.model.valueObject.EstadoTicket;

public record KafkaResponseDto(
                String eventId, // ← idempotencia (processed_events)
                String eventType, // ← TICKET_CREADO / CLASIFICADO / ...
                OffsetDateTime occurredAt, // ← cuándo pasó de verdad
                Long ticketId, // ← aggregate_id
                String codigo, // ← útil para logs/notificaciones
                String titulo, // ← contexto
                String categoria,
                Integer urgencia,
                BigDecimal probabilidad,
                EstadoTicket estado, // ← tipado
                String decisionId,
                long version) {
}
