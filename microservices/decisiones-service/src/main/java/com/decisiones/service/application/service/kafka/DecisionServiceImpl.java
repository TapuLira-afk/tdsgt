package com.decisiones.service.application.service.kafka;

import java.time.Instant;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.decisiones.service.domain.model.DecisionDocument;
import com.decisiones.service.domain.model.OutboxEvent;
import com.decisiones.service.graphql.codegen.OutboxStatusTO;
import com.decisiones.service.infrastructure.repository.DecisionRepository;
import com.decisiones.service.infrastructure.repository.OutboxRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.trazabilidad.common.dto.KafkaResponseDto;

import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Mono;

@Service
@RequiredArgsConstructor
public class DecisionServiceImpl {

    private final DecisionRepository decisionRepository;
    private final OutboxRepository outboxRepository;
    private final ObjectMapper objectMapper;

@Transactional
public Mono<DecisionDocument> crearDecision(DecisionDocument decision) {
    return decisionRepository.save(decision)
            .flatMap(saved -> {
                KafkaResponseDto payload = KafkaResponseDto.builder()
                        .eventId(saved.getEventId())
                        .eventType("TICKET_CLASIFICADO")
                        .ticketId(saved.getTicketId())
                        .codigo(saved.getCodigo())
                        .categoria(saved.getCategoria() != null ? saved.getCategoria().name() : null)
                        .urgencia(saved.getUrgencia())
                        .occurredAt(saved.getOccurredAt())
                        .build();

                OutboxEvent event = OutboxEvent.builder()
                        .aggregateId(saved.getEventId().toString())
                        .topic("tickets.events")
                        .payload(serializar(payload))       // 👈 ahora recibe el DTO
                        .status(OutboxStatusTO.PENDING)
                        .createdAt(Instant.now())
                        .build();
                return outboxRepository.save(event).thenReturn(saved);
            });
}

private String serializar(Object payload) {
    try {
        return objectMapper.writeValueAsString(payload);
    } catch (JsonProcessingException e) {
        throw new IllegalStateException("No se pudo serializar el payload del outbox", e);
    }
}
}