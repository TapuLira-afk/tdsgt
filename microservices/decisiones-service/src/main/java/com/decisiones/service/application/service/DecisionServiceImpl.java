package com.decisiones.service.application.service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.decisiones.service.application.usecases.DecisionService;
import com.decisiones.service.application.usecases.LayaDecisionService;
import com.decisiones.service.domain.model.DecisionDocument;
import com.decisiones.service.domain.model.OutboxEvent;
import com.decisiones.service.domain.valueobject.OutboxStatus;
import com.decisiones.service.infrastructure.repository.DecisionRepository;
import com.decisiones.service.infrastructure.repository.OutboxRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mongodb.DuplicateKeyException;
import com.trazabilidad.common.dto.KafkaResponseDto;
import com.trazabilidad.common.enums.EstadoTicket;
import com.trazabilidad.common.enums.EventType;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Mono;

/**
 * Orquesta el flujo: evento de entrada -> Laya -> decisión persistida ->
 * outbox.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DecisionServiceImpl implements DecisionService {

    private static final Duration LAYA_TIMEOUT = Duration.ofSeconds(120);
    private static final String TOPIC_DECISIONS = "decision.events";
    private static final int MAX_CONTEXTO = 2000;

    private final LayaDecisionService laya;
    private final DecisionRepository decisionRepository;
    private final OutboxRepository outboxRepository;
    private final ObjectMapper objectMapper;

    @Override
    public Mono<DecisionDocument> procesarEvento(KafkaResponseDto event) {
        Objects.requireNonNull(event, "event no puede ser null");
        if (event.eventId() == null) {
            return Mono.error(new IllegalArgumentException("eventId es obligatorio"));
        }

        return decisionRepository.existsById(event.eventId())
                .flatMap(exists -> {
                    if (Boolean.TRUE.equals(exists)) {
                        log.info("Evento {} ya procesado, se ignora", event.eventId());
                        return Mono.empty();
                    }
                    return laya.decidir(event.ticketId(), event.tituloDescripcion())
                            .timeout(LAYA_TIMEOUT)
                            .switchIfEmpty(Mono.error(new IllegalStateException(
                                    "Laya no devolvió decisión para el ticket " + event.ticketId())))
                            .flatMap(documento -> registrarDecision(enriquecer(documento, event)));
                })
                .onErrorResume(DuplicateKeyException.class, e -> {
                    log.warn("Colisión al guardar el evento {} (ya existía), se ignora", event.eventId());
                    return Mono.empty();
                });
    }

    @Override
    public Mono<DecisionDocument> registrarDecision(DecisionDocument document) {
        Objects.requireNonNull(document, "document no puede ser null");

        return decisionRepository.save(document)
                .flatMap(saved -> outboxRepository.save(construirOutbox(saved))
                        .doOnNext(outbox -> log.debug("Outbox {} creado para el ticket {}",
                                outbox.getId(), saved.getTicketId()))
                        .thenReturn(saved))
                .onErrorResume(DuplicateKeyException.class, e -> {
                    log.warn("La decisión del evento {} ya existía, se ignora", document.getEventId());
                    return Mono.empty();
                });
    }

    @Override
    public Mono<Boolean> existePorEvento(UUID eventId) {
        return eventId == null ? Mono.just(false) : decisionRepository.existsById(eventId);
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private DecisionDocument enriquecer(DecisionDocument document, KafkaResponseDto event) {
        document.setEventId(event.eventId());
        document.setEventType(EventType.TICKET_CLASIFICADO);
        document.setOccurredAt(event.occurredAt());
        document.setCodigo(event.codigo());
        if (document.getFechaDecision() == null) {
            document.setFechaDecision(LocalDateTime.now());
        }
        if (document.getContexto() == null) {
            document.setContexto(limitar(event.tituloDescripcion()));
        }
        return document;
    }

    private OutboxEvent construirOutbox(DecisionDocument decision) {
        return OutboxEvent.builder()
                .id(UUID.randomUUID().toString())
                .aggregateId(String.valueOf(decision.getTicketId()))
                .topic(TOPIC_DECISIONS)
                .eventType(EventType.TICKET_CLASIFICADO)
                .payload(serializarSalida(decision))
                .status(OutboxStatus.PENDING)
                .createdAt(Instant.now())
                .retryCount(0)
                .build();
    }

    private String serializarSalida(DecisionDocument decision) {
        KafkaResponseDto salida = KafkaResponseDto.builder()
                .eventId(UUID.randomUUID())
                .eventType(EventType.TICKET_CLASIFICADO.name())
                .occurredAt(Instant.now().toString())
                .ticketId(decision.getTicketId())
                .codigo(decision.getCodigo())
                .tituloDescripcion(decision.getContexto())
                .categoria(decision.getCategoria() == null ? null : decision.getCategoria().name())
                .urgencia(decision.getUrgencia() == null ? null : decision.getUrgencia().getValor())
                .probabilidad(decision.getProbabilidad() == null
                        ? null
                        : BigDecimal.valueOf(decision.getProbabilidad()))
                .estado(EstadoTicket.PROCESADO)
                .decisionId(String.valueOf(decision.getEventId()))
                .build();

        try {
            return objectMapper.writeValueAsString(salida);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("No se pudo serializar el evento de salida", e);
        }
    }

    private String limitar(String texto) {
        if (texto == null) {
            return null;
        }
        return texto.length() <= MAX_CONTEXTO ? texto : texto.substring(0, MAX_CONTEXTO);
    }
}
