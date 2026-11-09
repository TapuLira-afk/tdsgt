package com.tickets.service.application.services.kafka;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import java.util.concurrent.CompletableFuture;

import org.apache.kafka.clients.producer.RecordMetadata;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.test.util.ReflectionTestUtils;

import com.trazabilidad.common.dto.KafkaResponseDto;

@ExtendWith(MockitoExtension.class)
class TicketProducerServiceImplTest {

    private static final String TOPIC = "tickets.events";

    @Mock
    KafkaTemplate<String, Object> kafkaTemplate;
    @InjectMocks
    TicketProducerServiceImpl producer;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(producer, "topic", TOPIC);
    }

    // =========================================================
    // sendTicketEvent(KafkaResponseDto)
    // =========================================================

    @Test
    void sendTicketEvent_enviaObjetoConKeyIgualATicketId() {
        KafkaResponseDto event = KafkaResponseDto.builder()
                .ticketId(42L)
                .eventType("TICKET_CREADO")
                .build();

        // ✅ futuro construido ANTES del stub
        CompletableFuture<SendResult<String, Object>> future = futureOk();
        when(kafkaTemplate.send(anyString(), anyString(), any())).thenReturn(future);

        producer.sendTicketEvent(event);

        ArgumentCaptor<String> keyCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<Object> payloadCaptor = ArgumentCaptor.forClass(Object.class);
        verify(kafkaTemplate).send(eq(TOPIC), keyCaptor.capture(), payloadCaptor.capture());
        assertThat(keyCaptor.getValue()).isEqualTo("42");
        assertThat(payloadCaptor.getValue()).isSameAs(event);
    }

    @Test
    void sendTicketEvent_ticketIdNulo_keyEsStringNull() {
        KafkaResponseDto event = KafkaResponseDto.builder()
                .ticketId(null)
                .eventType("TICKET_CREADO")
                .build();

        CompletableFuture<SendResult<String, Object>> future = futureOk();
        when(kafkaTemplate.send(anyString(), anyString(), any())).thenReturn(future);

        producer.sendTicketEvent(event);

        verify(kafkaTemplate).send(eq(TOPIC), eq("null"), eq(event));
    }

    // =========================================================
    // sendTicketEventJson(key, payload)
    // =========================================================

    @Test
    void sendTicketEventJson_enviaPayloadStringConKeyDada() {
        CompletableFuture<SendResult<String, Object>> future = futureOk();
        when(kafkaTemplate.send(anyString(), anyString(), any())).thenReturn(future);

        producer.sendTicketEventJson("custom-key", "{\"foo\":\"bar\"}");

        verify(kafkaTemplate).send(TOPIC, "custom-key", "{\"foo\":\"bar\"}");
    }

    // =========================================================
    // Fallos asíncronos → NO propagan (solo se loguean)
    // =========================================================

    @Test
    void sendTicketEvent_falloEnFuture_noPropagaExcepcion() {
        CompletableFuture<SendResult<String, Object>> failed = CompletableFuture
                .failedFuture(new RuntimeException("broker caído"));
        when(kafkaTemplate.send(anyString(), anyString(), any())).thenReturn(failed);

        assertThatCode(() -> producer.sendTicketEvent(
                KafkaResponseDto.builder().ticketId(1L).build()))
                .doesNotThrowAnyException();

        verify(kafkaTemplate).send(eq(TOPIC), eq("1"), any());
    }

    @Test
    void sendTicketEvent_exitoso_noPropagaExcepcion() {
        CompletableFuture<SendResult<String, Object>> future = futureOk();
        when(kafkaTemplate.send(anyString(), anyString(), any())).thenReturn(future);

        assertThatCode(() -> producer.sendTicketEvent(
                KafkaResponseDto.builder().ticketId(2L).build()))
                .doesNotThrowAnyException();
    }

    // =========================================================
    // helpers
    // =========================================================

    /**
     * Construye el mock de SendResult y su stub de RecordMetadata
     * FUERA de cualquier when(...) abierto.
     */
    private CompletableFuture<SendResult<String, Object>> futureOk() {
        SendResult<String, Object> sendResult = mock(SendResult.class);
        RecordMetadata metadata = mock(RecordMetadata.class);
        when(metadata.topic()).thenReturn(TOPIC);
        when(metadata.partition()).thenReturn(0);
        when(metadata.offset()).thenReturn(42L);
        when(sendResult.getRecordMetadata()).thenReturn(metadata);
        return CompletableFuture.completedFuture(sendResult);
    }
}
