package com.decisiones.service.application.service.kafka;

import java.time.LocalDateTime;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.decisiones.service.application.usecases.DecisionConsumer;
import com.decisiones.service.application.usecases.LayaDecisionService;
import com.decisiones.service.domain.model.DecisionDocument;
import com.decisiones.service.graphql.codegen.EventTO;
import com.decisiones.service.infrastructure.repository.DecisionRepository;
import com.trazabilidad.common.dto.KafkaResponseDto;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class DecisionConsumerImpl implements DecisionConsumer {

    private static final String GROUP = "decision-notifier";

    private final LayaDecisionService laya;
    private final DecisionRepository repository;

    @KafkaListener(topics = "${kafka.topics.decision-events:decision.events}", groupId = GROUP, containerFactory = "kafkaListenerContainerFactory")
    @Transactional
    public void onEvent(KafkaResponseDto event, Acknowledgment ack) {
        log.info("📥 Recibido evento {} (eventId={}, ticket={})",
                event.eventType(), event.eventId(), event.ticketId());

        // Idempotencia: si ya lo procesamos, no hacemos nada
        if (repository.existsById(event.eventId()).block()) {
            log.warn("⚠️ Evento {} ya procesado, ignorando", event.eventId());
            ack.acknowledge();
            return;
        }

        try {
            // 1. Llamar a Laya (Mono) y bloquear hasta tener el documento
            DecisionDocument document = laya
                    .decidir(event.ticketId(), event.tituloDescripcion())
                    .block();

            if (document == null) {
                log.error("❌ Laya devolvió null para ticket={}", event.ticketId());
                ack.acknowledge(); // o no ackear según tu política
                return;
            }

            // 2. Completar los campos que faltan
            document.setEventId(event.eventId());
            document.setEventType(EventTO.valueOf(event.eventType()));
            document.setOccurredAt(event.occurredAt());
            document.setCodigo(event.codigo());
            document.setFechaDecision(LocalDateTime.now());

            // 3. Persistir (bloqueante, porque @Transactional lo requiere)
            DecisionDocument saved = repository.save(document).block();
            log.info("✅ Decisión guardada para ticket={} (eventId={})",
                    event.ticketId(), event.eventId());

            // 4. Acknowledge SOLO tras el save exitoso
            ack.acknowledge();

        } catch (Exception e) {
            log.error("❌ Error procesando evento {} para ticket={}",
                    event.eventId(), event.ticketId(), e);
            // No ackear → Kafka reentrega
            // (o ackear si tienes dead-letter queue, según tu política)
        }
    }
}