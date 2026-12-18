package com.decisiones.service.application.service.kafka;

import java.time.Duration;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Service;

import com.decisiones.service.application.usecases.DecisionConsumer;
import com.decisiones.service.application.usecases.DecisionService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.trazabilidad.common.dto.KafkaResponseDto;
import com.trazabilidad.common.enums.EventType;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Consumidor de eventos de tickets.
 *
 * <p>
 * Solo reacciona a {@code TICKET_CREADO}; el resto de eventos se confirman
 * y se descartan. La idempotencia la garantiza {@link DecisionService} por
 * {@code eventId}.
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DecisionConsumerImpl implements DecisionConsumer {

    private static final Duration TIMEOUT_PROCESO = Duration.ofSeconds(180);

    private final DecisionService decisionService;
    private final ObjectMapper objectMapper;

    @Override
    @KafkaListener(
        topics = "${kafka.topics.ticket-events:tickets.events}", 
        groupId = "${spring.kafka.consumer.group-id:decisiones-service-group}", 
        containerFactory = "kafkaListenerContainerFactory")
    public void onEvent(String eventJson, Acknowledgment acknowledgment) {
        if (eventJson == null || eventJson.isBlank()) {
            log.warn("Evento vacío, se descarta");
            acknowledgment.acknowledge();
            return;
        }

        try {
            KafkaResponseDto event = parseEvento(eventJson);

            if (event.eventId() == null) {
                log.warn("Evento sin eventId, se descarta");
                acknowledgment.acknowledge();
                return;
            }

            if (!EventType.TICKET_CREADO.name().equalsIgnoreCase(event.eventType())) {
                log.debug("Evento {} de tipo {} ignorado por decisiones-service",
                        event.eventId(), event.eventType());
                acknowledgment.acknowledge();
                return;
            }

            decisionService.procesarEvento(event).block(TIMEOUT_PROCESO);
            acknowledgment.acknowledge();
            log.info("Evento {} procesado (ticket {})", event.eventId(), event.ticketId());
        } catch (Exception e) {
            log.error("Error procesando el evento: {}", e.getMessage(), e);
            acknowledgment.acknowledge(); // Confirmar para no bloquear la partición
        }
    }

    /**
     * Tolera los dos formatos que puede haber en el topic:
     *  - Objeto JSON:           {"codigo":"TCK-...", ...}
     *  - String JSON envuelto:  "{\"codigo\":\"TCK-...\", ...}"  (doble encoding)
     */
    private KafkaResponseDto parseEvento(String eventJson) throws Exception {
        JsonNode nodo = objectMapper.readTree(eventJson);
        String jsonReal = nodo.isTextual() ? nodo.asText() : eventJson;
        return objectMapper.readValue(jsonReal, KafkaResponseDto.class);
    }
}