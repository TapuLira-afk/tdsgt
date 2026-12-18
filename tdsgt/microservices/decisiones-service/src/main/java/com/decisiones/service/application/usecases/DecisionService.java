package com.decisiones.service.application.usecases;

import java.util.UUID;

import com.decisiones.service.domain.model.DecisionDocument;
import com.trazabilidad.common.dto.KafkaResponseDto;

import reactor.core.publisher.Mono;

/**
 * Caso de uso principal del servicio de decisiones.
 */
public interface DecisionService {

    /**
     * Procesa un evento TICKET_CREADO: consulta a Laya, persiste la decisión
     * y encola el evento de salida en el outbox. Es idempotente por eventId.
     */
    Mono<DecisionDocument> procesarEvento(KafkaResponseDto event);

    /**
     * Persiste una decisión ya calculada y encola su publicación en Kafka.
     */
    Mono<DecisionDocument> registrarDecision(DecisionDocument document);

    /**
     * Indica si un evento ya fue procesado.
     */
    Mono<Boolean> existePorEvento(UUID eventId);
}
