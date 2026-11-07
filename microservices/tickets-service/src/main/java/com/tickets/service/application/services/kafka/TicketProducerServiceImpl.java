package com.tickets.service.application.services.kafka;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import com.tickets.service.application.usecases.TicketProducerService;
import com.trazabilidad.common.dto.KafkaResponseDto;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class TicketProducerServiceImpl implements TicketProducerService {

    @Value("${kafka.topics.ticket-events:tickets.events}")
    private String topic;

    private final KafkaTemplate<String, Object> kafkaTemplate;
    // Elimina el ObjectMapper si no lo usas para otra cosa

    @Override
    public void sendTicketEvent(KafkaResponseDto event) {
        // Enviamos el OBJETO, no el String
        send(String.valueOf(event.ticketId()), event);
    }

    @Override
    public void sendTicketEventJson(String key, String payload) {
        send(key, payload);
    }

    private void send(String key, Object payload) {
        kafkaTemplate.send(topic, key, payload)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Error enviando a Kafka key={}: {}", key, ex.getMessage());
                    } else {
                        var meta = result.getRecordMetadata();
                        log.info("Enviado → topic={}, partition={}, offset={}, key={}",
                                meta.topic(), meta.partition(), meta.offset(), key);
                    }
                });
    }
}
