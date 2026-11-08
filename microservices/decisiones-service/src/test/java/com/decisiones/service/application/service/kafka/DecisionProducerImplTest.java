package com.decisiones.service.application.service.kafka;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import org.apache.kafka.common.KafkaException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.reactivestreams.Publisher;

import com.decisiones.service.domain.model.OutboxEvent;

import reactor.core.publisher.Flux;
import reactor.kafka.sender.KafkaSender;
import reactor.kafka.sender.SenderRecord;
import reactor.kafka.sender.SenderResult;
import reactor.test.StepVerifier;

@ExtendWith(MockitoExtension.class)
class DecisionProducerImplTest {

    @Mock
    KafkaSender<String, String> kafkaSender;

    @InjectMocks
    DecisionProducerImpl producer;

    @Test
    void publicar_enviaRecordConTopicKeyValueYCorrelationCorrectos() {
        OutboxEvent event = evento("evt-1", "tickets.events", "ticket-42", "{\"foo\":\"bar\"}");

        SenderResult<String> result = mock(SenderResult.class);

        // ✅ doReturn evita la inferencia de <T> que fallaba con when().thenReturn(...)
        doReturn(Flux.just(result)).when(kafkaSender).send(any());

        StepVerifier.create(producer.publicar(event))
                .verifyComplete();

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Publisher<SenderRecord<String, String, String>>> captor = ArgumentCaptor
                .forClass(Publisher.class);
        verify(kafkaSender).send(captor.capture());

        SenderRecord<String, String, String> sent = Flux.from(captor.getValue()).blockFirst();
        assertThat(sent).isNotNull();

        // ✅ SenderRecord expone topic()/key()/value() directamente; no hay record()
        assertThat(sent.topic()).isEqualTo("tickets.events");
        assertThat(sent.key()).isEqualTo("ticket-42"); // aggregateId como key
        assertThat(sent.value()).isEqualTo("{\"foo\":\"bar\"}");
        assertThat(sent.correlationMetadata()).isEqualTo("evt-1"); // eventId como correlation
    }

    @Test
    void publicar_kafkaSenderVacio_completaSinError() {
        OutboxEvent event = evento("evt-1", "t", "k", "{}");
        doReturn(Flux.<SenderResult<String>>empty()).when(kafkaSender).send(any());

        StepVerifier.create(producer.publicar(event))
                .verifyComplete();
    }

    @Test
    void publicar_errorEnElEnvio_propagaKafkaExceptionConCausa() {
        OutboxEvent event = evento("evt-1", "tickets.events", "ticket-42", "{}");

        RuntimeException causa = new RuntimeException("broker caído");
        SenderResult<String> result = mock(SenderResult.class);
        when(result.exception()).thenReturn(causa);

        doReturn(Flux.just(result)).when(kafkaSender).send(any());

        StepVerifier.create(producer.publicar(event))
                .expectErrorSatisfies(err -> {
                    assertThat(err).isInstanceOf(KafkaException.class);
                    assertThat(err.getMessage()).contains("Error publicando el outbox evt-1");
                    assertThat(err.getCause()).isSameAs(causa);
                })
                .verify();
    }

    @Test
    void publicar_errorDelSender_propagaTalCual() {
        OutboxEvent event = evento("evt-1", "t", "k", "{}");
        doReturn(Flux.<SenderResult<String>>error(new RuntimeException("conexión perdida")))
                .when(kafkaSender).send(any());

        StepVerifier.create(producer.publicar(event))
                .expectErrorMessage("conexión perdida")
                .verify();
    }

    private OutboxEvent evento(String id, String topic, String key, String payload) {
        OutboxEvent e = new OutboxEvent();
        e.setId(id);
        e.setTopic(topic);
        e.setAggregateId(key);
        e.setPayload(payload);
        return e;
    }
}