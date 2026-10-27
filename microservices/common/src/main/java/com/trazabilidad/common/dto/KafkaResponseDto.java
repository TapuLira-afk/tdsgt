package com.trazabilidad.common.dto;

import java.math.BigDecimal;
import java.util.UUID;

import com.trazabilidad.common.enums.EstadoTicket;

import lombok.Builder;
@Builder 
public record KafkaResponseDto(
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
