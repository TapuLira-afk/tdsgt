package com.tickets.service.application.services.kafka;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.support.Acknowledgment;

import com.tickets.service.application.usecases.TicketService;
import com.tickets.service.infraestructure.repository.ProcessedEventRepository;
import com.tickets.service.model.ProcessedEvent;
import com.trazabilidad.common.dto.KafkaResponseDto;
import com.trazabilidad.common.enums.EventType;

import jakarta.persistence.EntityNotFoundException;

@ExtendWith(MockitoExtension.class)
class TicketConsumerServiceImplTest {

    @Mock
    ProcessedEventRepository processedRepo;
    @Mock
    TicketService ticketService;
    @Mock
    Acknowledgment ack;

    @InjectMocks
    TicketConsumerServiceImpl consumer;

    // =========================================================
    // 1) Filtrado por tipo
    // =========================================================

    @Test
    void onEvent_eventTypeNulo_ackSinProcesar() {
        // ✅ eventId real, eventType null
        consumer.onEvent(evento(UUID.randomUUID(), null, 1L), ack);

        verify(ack).acknowledge();
        verifyNoInteractions(processedRepo, ticketService);
    }

    @Test
    void onEvent_eventTypeBlanco_ackSinProcesar() {
        consumer.onEvent(evento(UUID.randomUUID(), "   ", 1L), ack);

        verify(ack).acknowledge();
        verifyNoInteractions(processedRepo, ticketService);
    }

    @Test
    void onEvent_eventTypeInvalido_ackSinProcesar() {
        consumer.onEvent(evento(UUID.randomUUID(), "NO_EXISTE", 1L), ack);

        verify(ack).acknowledge();
        verifyNoInteractions(processedRepo, ticketService);
    }

    @Test
    void onEvent_ticketCreadoExcluido_ackSinProcesar() {
        consumer.onEvent(evento(UUID.randomUUID(), EventType.TICKET_CREADO.name(), 1L), ack);

        verify(ack).acknowledge();
        verifyNoInteractions(processedRepo, ticketService);
    }

    // =========================================================
    // 2) Idempotencia atómica
    // =========================================================

    @Test
    void onEvent_duplicado_ackSinLogicaNegocio() {
        when(processedRepo.saveAndFlush(any(ProcessedEvent.class)))
                .thenThrow(new DataIntegrityViolationException("dup"));

        consumer.onEvent(evento(UUID.randomUUID(), EventType.TICKET_CLASIFICADO.name(), 1L), ack);

        verify(ack).acknowledge();
        verify(ticketService, never()).aplicarDecision(any(), any(), any(), any(), any());
    }

    // =========================================================
    // 3) TICKET_CLASIFICADO
    // =========================================================

    @Test
    void onEvent_ticketClasificado_happyPath() {
        KafkaResponseDto event = evento(UUID.randomUUID(), EventType.TICKET_CLASIFICADO.name(), 42L);
        when(processedRepo.saveAndFlush(any(ProcessedEvent.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        consumer.onEvent(event, ack);

        verify(processedRepo).saveAndFlush(any(ProcessedEvent.class));
        verify(ticketService).aplicarDecision(
                eq(42L),
                eq(event.categoria()),
                eq(event.urgencia()),
                eq(event.probabilidad()),
                eq(event.decisionId()));
        verify(ack).acknowledge();
    }

    @Test
    void onEvent_ticketClasificadoSinTicketId_rethrowSinAck() {
        KafkaResponseDto event = evento(UUID.randomUUID(), EventType.TICKET_CLASIFICADO.name(), null);
        when(processedRepo.saveAndFlush(any(ProcessedEvent.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        assertThatThrownBy(() -> consumer.onEvent(event, ack))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Evento sin ticketId");

        verify(ticketService, never()).aplicarDecision(any(), any(), any(), any(), any());
        // El catch (Exception) rethrow sin ack
        verify(ack, never()).acknowledge();
    }

    @Test
    void onEvent_ticketClasificado_entityNotFoundAckSinPropagar() {
        KafkaResponseDto event = evento(UUID.randomUUID(), EventType.TICKET_CLASIFICADO.name(), 99L);
        when(processedRepo.saveAndFlush(any(ProcessedEvent.class)))
                .thenAnswer(inv -> inv.getArgument(0));
        when(ticketService.aplicarDecision(eq(99L), any(), any(), any(), any()))
                .thenThrow(new EntityNotFoundException("ticket borrado"));

        // No debe propagar
        consumer.onEvent(event, ack);

        verify(ack).acknowledge();
    }

    @Test
    void onEvent_ticketClasificado_otraExcepcion_rethrowSinAck() {
        KafkaResponseDto event = evento(UUID.randomUUID(), EventType.TICKET_CLASIFICADO.name(), 1L);
        when(processedRepo.saveAndFlush(any(ProcessedEvent.class)))
                .thenAnswer(inv -> inv.getArgument(0));
        when(ticketService.aplicarDecision(eq(1L), any(), any(), any(), any()))
                .thenThrow(new RuntimeException("fallo de negocio"));

        assertThatThrownBy(() -> consumer.onEvent(event, ack))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("fallo de negocio");

        // Rollback → no ack
        verify(ack, never()).acknowledge();
    }

    // =========================================================
    // 4) Resto de tipos: solo notifican (no tocan TicketService)
    // =========================================================

    @Test
    void onEvent_ticketProcesado_ackSinTocarTicketService() {
        when(processedRepo.saveAndFlush(any(ProcessedEvent.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        consumer.onEvent(evento(UUID.randomUUID(), EventType.TICKET_PROCESADO.name(), 5L), ack);

        verify(ack).acknowledge();
        verifyNoInteractions(ticketService);
    }

    @Test
    void onEvent_ticketError_ackSinTocarTicketService() {
        when(processedRepo.saveAndFlush(any(ProcessedEvent.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        consumer.onEvent(evento(UUID.randomUUID(), EventType.TICKET_ERROR.name(), 6L), ack);

        verify(ack).acknowledge();
        verifyNoInteractions(ticketService);
    }

    @Test
    void onEvent_ticketActualizadoManual_ackSinTocarTicketService() {
        when(processedRepo.saveAndFlush(any(ProcessedEvent.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        consumer.onEvent(evento(UUID.randomUUID(), EventType.TICKET_ACTUALIZADO_MANUAL.name(), 7L), ack);

        verify(ack).acknowledge();
        verifyNoInteractions(ticketService);
    }

    // =========================================================
    // helper
    // =========================================================

    private KafkaResponseDto evento(UUID eventId, String eventType, Long ticketId) {
        return KafkaResponseDto.builder()
                .eventId(eventId)
                .eventType(eventType)
                .ticketId(ticketId)
                .codigo("TCK-" + ticketId)
                .categoria("SOPORTE")
                .urgencia(3)
                .probabilidad(BigDecimal.valueOf(0.9))
                .decisionId("dec-1")
                .build();
    }
}