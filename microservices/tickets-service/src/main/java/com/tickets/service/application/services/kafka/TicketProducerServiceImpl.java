package com.tickets.service.application.services.kafka;

import java.util.concurrent.ExecutionException;

import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import com.tickets.service.application.usecases.TicketProducerService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j 
@Service 
@RequiredArgsConstructor 
public class TicketProducerServiceImpl implements TicketProducerService{
    private static final String TOPIC_NAME = "tickets.service";
    private final KafkaTemplate<String, Object> kafkaTemplate;

    private void sendKafkaMessage(String topic, Object message) {
        ProducerRecord<String, Object> item = new ProducerRecord<>(topic, message);
        RecordMetadata metadata;
        try {
            metadata = kafkaTemplate.send(item).get().getRecordMetadata();
            long offset = metadata.offset();
            int partition = metadata.partition();
            log.info(
                    "Message sent successfully to partition {} with offset {} for the topic {}",
                    partition,
                    offset,
                    topic);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("Thread was interrupted while sending Kafka message: {}", e.getMessage());
        } catch (ExecutionException e) {
            log.error("Some Error Occurred during message sending: {}", e.getMessage());
        }
    }

    public void sendFileCreateMessage(Object message) {
        sendKafkaMessage(TOPIC_NAME, message);
    }

    public void sendPaymentUpdate(Object message) {
        // sendKafkaMessage("payment-requests", message);
    }
}
