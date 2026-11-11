package com.tickets.service.application.services.kafka;

import java.time.Instant;
import java.util.EnumSet;
import java.util.Set;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tickets.service.application.usecases.TicketConsumerService;
import com.tickets.service.application.usecases.TicketService;
import com.tickets.service.infraestructure.repository.ProcessedEventRepository;
import com.tickets.service.model.ProcessedEvent;
import com.trazabilidad.common.dto.KafkaResponseDto;
import com.trazabilidad.common.enums.EventType;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class TicketConsumerServiceImpl implements TicketConsumerService {

    private static final String GROUP = "ticket-notifier";

    private final ProcessedEventRepository processedRepo;
    private final TicketService ticketService;

    /**
     * Eventos que este consumidor procesa. TICKET_CREADO se excluye a propósito:
     * lo produce el propio tickets-service y no debe notificarse a sí mismo.
     */
    private static final Set<EventType> EVENTOS_DE_VUELTA = EnumSet.of(
            EventType.TICKET_CLASIFICADO,
            EventType.TICKET_PROCESADO,
            EventType.TICKET_ERROR,
            EventType.TICKET_ACTUALIZADO_MANUAL,
            EventType.TICKET_CORREGIDO // <-- AÑADIDO
    );

    @KafkaListener(topics = "${kafka.topics.decision-events:decision.events}", groupId = "${spring.kafka.consumer.group-id:tickets-service-group}", containerFactory = "kafkaListenerContainerFactory")
    @Transactional
    public void onEvent(KafkaResponseDto event, Acknowledgment ack) {

        // 1. Filtrar: solo eventos "de vuelta"
        EventType tipo = parsearEventType(event.eventType());
        if (tipo == null || !EVENTOS_DE_VUELTA.contains(tipo)) {
            ack.acknowledge();
            return;
        }

        log.info("📥 Recibido evento {} (eventId={}, ticket={})",
                event.eventType(), event.eventId(), event.ticketId());

        // 2. IDEMPOTENCIA ATÓMICA: insertar el marcador ANTES de la lógica.
        // saveAndFlush → el INSERT se ejecuta AHORA; si ya existe, el unique
        // constraint lanza DataIntegrityViolationException.
        try {
            processedRepo.saveAndFlush(ProcessedEvent.builder()
                    .eventId(event.eventId())
                    .consumerGroup(GROUP)
                    .processedAt(Instant.now())
                    .build());
        } catch (DataIntegrityViolationException e) {
            log.info("⏭️  Evento {} ya procesado por {}, ignorando", event.eventId(), GROUP);
            ack.acknowledge();
            return;
        }

        // 3. Lógica de negocio
        try {
            switch (tipo) {
                case TICKET_CLASIFICADO -> {
                    aplicarClasificacion(event);
                    notificarClasificacion(event);
                }
                case TICKET_PROCESADO -> notificarProcesado(event);
                case TICKET_ERROR -> alertarError(event);
                case TICKET_ACTUALIZADO_MANUAL -> notificarCambioManual(event);
                case TICKET_CORREGIDO -> { // <-- NUEVO CASO
                    aplicarCorreccion(event);
                    notificarCorreccion(event);
                }
                default -> log.warn("⚠️  Tipo no manejado: {}", tipo);
            }

            ack.acknowledge();
            log.info("✅ Evento {} procesado correctamente", event.eventId());

        } catch (EntityNotFoundException e) {
            // Ticket borrado entre medias: no tiene sentido reintentar.
            log.warn("⚠️  Evento {} descartado: {}", event.eventId(), e.getMessage());
            ack.acknowledge();
        } catch (Exception e) {
            // Rollback → el ProcessedEvent también se borra → Kafka reentrega
            log.error("❌ Error procesando evento {} (ticket {}): {}",
                    event.eventId(), event.ticketId(), e.getMessage(), e);
            throw e;
        }
    }

    private void aplicarClasificacion(KafkaResponseDto event) {
        if (event.ticketId() == null) {
            throw new IllegalArgumentException("Evento sin ticketId: " + event.eventId());
        }
        ticketService.aplicarDecision(
                event.ticketId(),
                event.categoria(),
                event.urgencia(),
                event.probabilidad(),
                event.decisionId());
    }

    private EventType parsearEventType(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        try {
            return EventType.valueOf(valor.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    // --- NUEVO MÉTODO: Lógica de la corrección ---
    private void aplicarCorreccion(KafkaResponseDto event) {
        if (event.ticketId() == null) {
            throw new IllegalArgumentException("Evento sin ticketId: " + event.eventId());
        }

        // Delegamos la actualización al TicketService.
        // Le pasamos la nueva categoría y urgencia (que ya vienen en el evento como los
        // valores corregidos).
        ticketService.aplicarCorreccion(
                event.ticketId(),
                event.categoria(),
                event.urgencia(),
                event.decisionId());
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

    // --- NUEVO MÉTODO: Notificación de corrección ---
    private void notificarCorreccion(KafkaResponseDto event) {
        log.info("🔁 [NOTIFICACIÓN] Ticket {} corregido manualmente a categoría {} (urgencia {})",
                event.codigo(), event.categoria(), event.urgencia());
    }
}