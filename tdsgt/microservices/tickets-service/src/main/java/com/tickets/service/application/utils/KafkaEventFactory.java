package com.tickets.service.application.utils;

import org.springframework.stereotype.Component;

import com.tickets.service.model.Ticket;
import com.trazabilidad.common.dto.KafkaResponseDto;
import com.trazabilidad.common.enums.EventType;

import java.time.Instant;
import java.util.UUID;

@Component
public class KafkaEventFactory {
    public KafkaResponseDto buildEvent(Ticket ticket, EventType tipo) {
        return new KafkaResponseDto(
                UUID.randomUUID(),
                tipo.name(),
                Instant.now()
                        .toString(),
                ticket.getId(),
                ticket.getCodigo(),
                ticket.getTitulo() + " - " + ticket.getDescripcion(),
                ticket.getCategoria(),
                ticket.getUrgencia(),
                ticket.getProbabilidad(),
                ticket.getEstado(),
                ticket.getDecisionId(),
                ticket.getVersion());
    }
}