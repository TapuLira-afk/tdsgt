package com.tickets.service.application.services.kafka;

import com.tickets.service.application.usecases.TicketConsumerService;
import com.tickets.service.infraestructure.repository.ProcessedEventRepository;
import com.tickets.service.model.ProcessedEvent;
import com.trazabilidad.common.dto.KafkaResponseDto;
import com.trazabilidad.common.enums.EventType;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Slf4j
@Service
@RequiredArgsConstructor
public class TicketConsumerServiceImpl implements TicketConsumerService {

    private static final String GROUP = "ticket-notifier";

    private final ProcessedEventRepository processedRepo;

    @KafkaListener(topics = "${kafka.topics.ticket-events:tickets.events}", groupId = GROUP, containerFactory = "kafkaListenerContainerFactory")
    @Transactional
    public void onEvent(KafkaResponseDto event, Acknowledgment ack) {

        log.info("📥 Recibido evento {} (eventId={}, ticket={})",
                event.eventType(), event.eventId(), event.ticketId());

        // 1. IDEMPOTENCIA ATÓMICA: insertar el marcador ANTES de la lógica.
        // saveAndFlush → el INSERT se ejecuta AHORA (no al commit).
        // Si ya existe, el unique constraint lanza DataIntegrityViolationException.
        try {
            processedRepo.saveAndFlush(ProcessedEvent.builder()
                    .eventId(event.eventId())
                    .consumerGroup(GROUP)
                    .processedAt(Instant.now())
                    .build());
        } catch (DataIntegrityViolationException e) {
            log.info("⏭️  Evento {} ya procesado por {}, ignorando",
                    event.eventId(), GROUP);
            ack.acknowledge();
            return;
        }

        // 2. Enrutar por tipo (parser null-safe)
        EventType tipo = parsearEventType(event.eventType());
        if (tipo == null) {
            log.warn("⚠️  Tipo de evento desconocido: {}. Se marca como procesado.",
                    event.eventType());
            ack.acknowledge();
            return;
        }

        // 3. Lógica de negocio
        try {
            switch (tipo) {
                case TICKET_CREADO -> notificarCreacion(event);
                case TICKET_CLASIFICADO -> notificarClasificacion(event);
                case TICKET_PROCESADO -> notificarProcesado(event);
                case TICKET_ERROR -> alertarError(event);
                case TICKET_ACTUALIZADO_MANUAL -> notificarCambioManual(event);
            }

            // 4. Acknowledge (commit del offset)
            ack.acknowledge();
            log.info("✅ Evento {} procesado correctamente", event.eventId());

        } catch (Exception e) {
            // Rollback → el ProcessedEvent también se borra → Kafka reentrega
            log.error("❌ Error procesando evento {} (ticket {}): {}",
                    event.eventId(), event.ticketId(), e.getMessage(), e);
            throw e; // relanzar para que @Transactional haga rollback
        }
    }

    private EventType parsearEventType(String valor) {
        if (valor == null || valor.isBlank())
            return null;
        try {
            return EventType.valueOf(valor.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    // ---------- Lógica de negocio (simulada por ahora) ----------

    private void notificarCreacion(KafkaResponseDto event) {
        log.info("📧 [NOTIFICACIÓN] Ticket {} creado: '{}'",
                event.codigo(), event.tituloDescripcion());
    }

    private void notificarClasificacion(KafkaResponseDto event) {
        log.info("🏷️  [NOTIFICACIÓN] Ticket {} clasificado como {} (urgencia {})",
                event.codigo(), event.categoria(), event.urgencia());
    }

    private void notificarProcesado(KafkaResponseDto event) {
        log.info("🎉 [NOTIFICACIÓN] Ticket {} procesado correctamente", event.codigo());
    }

    private void alertarError(KafkaResponseDto event) {
        log.warn("🚨 [ALERTA] Ticket {} en estado ERROR", event.codigo());
    }

    private void notificarCambioManual(KafkaResponseDto event) {
        log.info("✏️  [NOTIFICACIÓN] Ticket {} actualizado manualmente", event.codigo());
    }
}
