package com.tickets.service.application.services.kafka;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import com.tickets.service.application.usecases.TicketProducerService;
import com.tickets.service.infraestructure.adapters.dto.in.KafkaResponseDto;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class TicketProducerServiceImpl implements TicketProducerService {

    private static final String TOPIC = "tickets.service";

    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Override
    public void sendTicketEvent(KafkaResponseDto event) {
        String key = String.valueOf(event.ticketId());
        send(key, event);
    }

    @Override
    public void sendTicketEventJson(String key, String payload) {
        send(key, payload);
    }

    private void send(String key, Object payload) {
        kafkaTemplate.send(TOPIC, key, payload)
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