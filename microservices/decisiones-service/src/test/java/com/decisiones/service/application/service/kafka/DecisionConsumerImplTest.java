package com.decisiones.service.application.service.kafka;

import static org.mockito.Mockito.*;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.support.Acknowledgment;

import com.decisiones.service.application.usecases.DecisionService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.trazabilidad.common.dto.KafkaResponseDto;

import reactor.core.publisher.Mono;

@ExtendWith(MockitoExtension.class)
class DecisionConsumerImplTest {

    @Mock
    DecisionService decisionService;
    @Mock
    ObjectMapper objectMapper;
    @Mock
    Acknowledgment ack;

    @InjectMocks
    DecisionConsumerImpl consumer;

    // =========================================================
    // Eventos descartados
    // =========================================================

    @Test
    void onEvent_nulo_ackSinParsear() {
        consumer.onEvent(null, ack);

        verify(ack).acknowledge();
        verifyNoInteractions(objectMapper, decisionService);
    }

    @Test
    void onEvent_blanco_ackSinParsear() {
        consumer.onEvent("   ", ack);

        verify(ack).acknowledge();
        verifyNoInteractions(objectMapper, decisionService);
    }

    @Test
    void onEvent_sinEventId_ackSinProcesar() throws Exception {
        String json = "{\"eventType\":\"TICKET_CREADO\"}";
        KafkaResponseDto event = mock(KafkaResponseDto.class);
        when(event.eventId()).thenReturn(null); // UUID null, OK
        when(objectMapper.readValue(json, KafkaResponseDto.class)).thenReturn(event);

        consumer.onEvent(json, ack);

        verify(ack).acknowledge();
        verifyNoInteractions(decisionService);
    }

    @Test
    void onEvent_tipoDistinto_ackSinProcesar() throws Exception {
        String json = "{\"eventId\":\"e1\",\"eventType\":\"TICKET_ACTUALIZADO\"}";
        KafkaResponseDto event = mock(KafkaResponseDto.class);
        when(event.eventId()).thenReturn(UUID.randomUUID()); // ✅ UUID
        when(event.eventType()).thenReturn("TICKET_ACTUALIZADO");
        when(objectMapper.readValue(json, KafkaResponseDto.class)).thenReturn(event);

        consumer.onEvent(json, ack);

        verify(ack).acknowledge();
        verifyNoInteractions(decisionService);
    }

    @Test
    void onEvent_jsonInvalido_ackSinPropagar() throws Exception {
        when(objectMapper.readValue("no-json", KafkaResponseDto.class))
                .thenThrow(new RuntimeException("JSON inválido"));

        consumer.onEvent("no-json", ack);

        verify(ack).acknowledge();
        verifyNoInteractions(decisionService);
    }

    // =========================================================
    // Flujo feliz
    // =========================================================

    @Test
    void onEvent_ticketCreado_procesaYAck() throws Exception {
        String json = "{\"eventId\":\"e1\",\"eventType\":\"TICKET_CREADO\",\"ticketId\":42}";
        UUID eventId = UUID.randomUUID();
        KafkaResponseDto event = mock(KafkaResponseDto.class);
        when(event.eventId()).thenReturn(eventId); // ✅ UUID
        when(event.eventType()).thenReturn("TICKET_CREADO");
        when(event.ticketId()).thenReturn(42L); // Long — como antes
        when(objectMapper.readValue(json, KafkaResponseDto.class)).thenReturn(event);
        when(decisionService.procesarEvento(event)).thenReturn(Mono.empty());

        consumer.onEvent(json, ack);

        verify(decisionService).procesarEvento(event);
        verify(ack).acknowledge();
    }

    @Test
    void onEvent_ticketCreadoEnMinusculas_procesaPorEqualsIgnoreCase() throws Exception {
        String json = "{\"eventId\":\"e1\",\"eventType\":\"ticket_creado\",\"ticketId\":7}";
        KafkaResponseDto event = mock(KafkaResponseDto.class);
        when(event.eventId()).thenReturn(UUID.randomUUID()); // ✅ UUID
        when(event.eventType()).thenReturn("ticket_creado");
        when(objectMapper.readValue(json, KafkaResponseDto.class)).thenReturn(event);
        when(decisionService.procesarEvento(event)).thenReturn(Mono.empty());

        consumer.onEvent(json, ack);

        verify(decisionService).procesarEvento(event);
        verify(ack).acknowledge();
    }

    @Test
    void onEvent_excepcionEnProcesar_ackSinPropagar() throws Exception {
        String json = "{\"eventId\":\"e1\",\"eventType\":\"TICKET_CREADO\"}";
        KafkaResponseDto event = mock(KafkaResponseDto.class);
        when(event.eventId()).thenReturn(UUID.randomUUID()); // ✅ UUID
        when(event.eventType()).thenReturn("TICKET_CREADO");
        when(objectMapper.readValue(json, KafkaResponseDto.class)).thenReturn(event);
        when(decisionService.procesarEvento(event))
                .thenReturn(Mono.error(new RuntimeException("motor caído")));

        consumer.onEvent(json, ack);

        verify(ack).acknowledge();
    }
}