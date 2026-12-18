package com.decisiones.service.application.service.kafka;

import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.KafkaException;
import org.springframework.stereotype.Component;

import com.decisiones.service.application.usecases.DecisionProducer;
import com.decisiones.service.domain.model.OutboxEvent;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Mono;
import reactor.kafka.sender.KafkaSender;
import reactor.kafka.sender.SenderRecord;

/**
 * Publica el payload crudo del outbox (JSON ya serializado) en Kafka.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DecisionProducerImpl implements DecisionProducer {

    private final KafkaSender<String, String> kafkaSender;

    @Override
    public Mono<Void> publicar(OutboxEvent event) {
        ProducerRecord<String, String> record = new ProducerRecord<>(
                event.getTopic(),
                event.getAggregateId(),
                event.getPayload());

        SenderRecord<String, String, String> senderRecord = SenderRecord.create(record, event.getId());

        return kafkaSender.send(Mono.just(senderRecord))
                .doOnNext(result -> {
                    if (result.exception() != null) {
                        throw new KafkaException("Error publicando el outbox " + event.getId(),
                                result.exception());
                    }
                    log.debug("Outbox {} publicado en {} (offset {})", event.getId(), event.getTopic(),
                            result.recordMetadata() == null ? "-" : result.recordMetadata().offset());
                })
                .then();
    }
}
