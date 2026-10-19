package com.tickets.service.application.services.kafka;

import com.tickets.service.application.usecases.TicketConsumerService;
import com.tickets.service.infraestructure.adapters.dto.in.KafkaResponseDto;
import com.tickets.service.infraestructure.repository.ProcessedEventRepository;
import com.tickets.service.model.ProcessedEvent;
import com.tickets.service.model.valueObject.EventType;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Slf4j
@Service
@RequiredArgsConstructor
public class TicketConsumerServiceImpl implements TicketConsumerService {
    /**
     * Identifica a este consumer en processed_events. Distinto por cada tipo de
     * consumer.
     */
    private static final String GROUP = "ticket-notifier";

    private final ProcessedEventRepository processedRepo;

    @KafkaListener(topics = "${kafka.topics.ticket-events:tickets.events}", groupId = GROUP, containerFactory = "kafkaListenerContainerFactory")
    @Transactional
    public void onEvent(KafkaResponseDto event, Acknowledgment ack) {

        log.info("📥 Recibido evento {} (eventId={}, ticket={})",
                event.eventType(), event.eventId(), event.ticketId());

        // 1. IDEMPOTENCIA: ¿ya procesamos este evento con este grupo?
        if (processedRepo.existsByEventIdAndConsumerGroup(event.eventId(), GROUP)) {
            log.info("⏭️  Evento {} ya procesado por {}, ignorando",
                    event.eventId(), GROUP);
            ack.acknowledge();
            return;
        }

        // 2. Enrutar por tipo de evento
        EventType tipo = EventType.fromString(event.eventType()).orElse(null);
        if (tipo == null) {
            log.warn("⚠️  Tipo de evento desconocido: {}. Se ignora y se marca como procesado.",
                    event.eventType());
            // Lo marcamos igualmente para que si Kafka lo reentrega, no vuelva a pasar
            processedRepo.save(ProcessedEvent.builder()
                    .eventId(event.eventId())
                    .consumerGroup(GROUP)
                    .processedAt(Instant.now())
                    .build());
            ack.acknowledge();
            return;
        }

        // 3. Procesar el evento (lógica de negocio)
        try {
            switch (tipo) {
                case TICKET_CREADO -> notificarCreacion(event);
                case TICKET_CLASIFICADO -> notificarClasificacion(event);
                case TICKET_PROCESADO -> notificarProcesado(event);
                case TICKET_ERROR -> alertarError(event);
                case TICKET_ACTUALIZADO_MANUAL -> notificarCambioManual(event);
            }

            // 4. Marcar como procesado (misma transacción que la lógica)
            processedRepo.save(ProcessedEvent.builder()
                    .eventId(event.eventId())
                    .consumerGroup(GROUP)
                    .processedAt(Instant.now())
                    .build());

            // 5. Acknowledge (commit del offset en Kafka)
            ack.acknowledge();
            log.info("✅ Evento {} procesado correctamente", event.eventId());

        } catch (Exception e) {
            // NO hacemos ack → Kafka reentrega el mensaje
            log.error("❌ Error procesando evento {} (ticket {}): {}",
                    event.eventId(), event.ticketId(), e.getMessage(), e);
            // Relanzamos para que el offset NO se commitee
            throw new RuntimeException("Fallo procesando evento " + event.eventId(), e);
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
