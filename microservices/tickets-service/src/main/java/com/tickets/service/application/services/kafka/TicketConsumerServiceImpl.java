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
import java.util.EnumSet;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class TicketConsumerServiceImpl implements TicketConsumerService {

    private static final String GROUP = "ticket-notifier";

    private final ProcessedEventRepository processedRepo;

    /** Eventos que este consumidor procesa. TICKET_CREADO se excluye a propósito:
     *  lo produce el propio tickets-service y no debe notificarse a sí mismo. */
    private static final Set<EventType> EVENTOS_DE_VUELTA = EnumSet.of(
            EventType.TICKET_CLASIFICADO,
            EventType.TICKET_PROCESADO,
            EventType.TICKET_ERROR,
            EventType.TICKET_ACTUALIZADO_MANUAL);

    @KafkaListener(
            topics = "${kafka.topics.ticket-events:tickets.events}",
            groupId = GROUP,
            containerFactory = "kafkaListenerContainerFactory")
    @Transactional
    public void onEvent(KafkaResponseDto event, Acknowledgment ack) {

        // 1. Parsear y filtrar: solo eventos "de vuelta"
        EventType tipo = parsearEventType(event.eventType());
        if (tipo == null || !EVENTOS_DE_VUELTA.contains(tipo)) {
            // Se ackea para no bloquear el offset; no es un error, es ruido
            ack.acknowledge();
            return;
        }

        log.info("📥 Recibido evento {} (eventId={}, ticket={})",
                event.eventType(), event.eventId(), event.ticketId());

        // 2. IDEMPOTENCIA ATÓMICA: insertar el marcador ANTES de la lógica.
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

        // 3. Lógica de negocio
        try {
            switch (tipo) {
                case TICKET_CLASIFICADO -> notificarClasificacion(event);
                case TICKET_PROCESADO -> notificarProcesado(event);
                case TICKET_ERROR -> alertarError(event);
                case TICKET_ACTUALIZADO_MANUAL -> notificarCambioManual(event);
                default -> log.warn("⚠️  Tipo no manejado: {}", tipo);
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