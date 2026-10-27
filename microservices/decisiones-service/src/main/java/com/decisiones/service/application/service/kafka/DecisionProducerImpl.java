package com.decisiones.service.application.service.kafka;

import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.stereotype.Component;

import com.decisiones.service.application.usecases.DecisionProducer;
import com.decisiones.service.domain.model.OutboxEvent;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Mono;
import reactor.kafka.sender.KafkaSender;
import reactor.kafka.sender.SenderRecord;

@Slf4j
@Component
@RequiredArgsConstructor
public class DecisionProducerImpl implements DecisionProducer {
        private final KafkaSender<String, Object> sender;

        /**
         * Publica un OutboxEvent en Kafka.
         * Devuelve Mono<Void> que se completa cuando Kafka confirma (acks=all).
         */
        public Mono<Void> publicar(OutboxEvent event) {
                return sender.send(Mono.just(
                                SenderRecord.create(
                                                new ProducerRecord<>(
                                                                event.getTopic(),
                                                                event.getAggregateId(),
                                                                event.getPayload()),
                                                event.getId()))) // correlation metadata = id del outbox
                                .doOnNext(result -> log.info(
                                                "✅ Evento {} publicado en topic={} offset={} partition={}",
                                                result.correlationMetadata(),
                                                result.recordMetadata().topic(),
                                                result.recordMetadata().offset(),
                                                result.recordMetadata().partition()))
                                .doOnError(e -> log.error(
                                                "❌ Error publicando outbox {} en topic={}",
                                                event.getId(), event.getTopic(), e))
                                .then();
        }
}
