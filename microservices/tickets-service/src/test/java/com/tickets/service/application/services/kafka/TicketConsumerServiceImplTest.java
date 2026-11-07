package com.tickets.service.application.services.kafka;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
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

import jakarta.persistence.EntityNotFoundException;

@ExtendWith(MockitoExtension.class)
class TicketConsumerServiceImplTest {

    @Mock
    private ProcessedEventRepository processedRepo;
    @Mock
    private TicketService ticketService;

    @InjectMocks
    private TicketConsumerServiceImpl consumer;

    private static KafkaResponseDto clasificacion(UUID eventId) {
        return new KafkaResponseDto(eventId, "TICKET_CLASIFICADO", "2026-01-01T00:00:00Z",
                7L, "TCK-2026-000007", "t - d", "soporte", 2,
                new BigDecimal("0.87"), com.trazabilidad.common.enums.EstadoTicket.PROCESADO,
                "dec-1", 0L);
    }

    @Test
    @DisplayName("Aplica la decisión al ticket y hace ack")
    void aplicaClasificacion() {
        Acknowledgment ack = mock(Acknowledgment.class);
        UUID eventId = UUID.randomUUID();

        consumer.onEvent(clasificacion(eventId), ack);

        verify(ticketService).aplicarDecision(7L, "soporte", 2, new BigDecimal("0.87"), "dec-1");
        verify(ack).acknowledge();
    }

    @Test
    @DisplayName("Un evento duplicado se ignora y se ackea sin tocar el ticket")
    void eventoDuplicado() {
        Acknowledgment ack = mock(Acknowledgment.class);
        when(processedRepo.saveAndFlush(any(ProcessedEvent.class)))
                .thenThrow(new DataIntegrityViolationException("duplicado"));

        consumer.onEvent(clasificacion(UUID.randomUUID()), ack);

        verifyNoInteractions(ticketService);
        verify(ack).acknowledge();
    }

    @Test
    @DisplayName("Los eventos propios (TICKET_CREADO) se descartan")
    void ignoraEventosPropios() {
        Acknowledgment ack = mock(Acknowledgment.class);
        KafkaResponseDto event = new KafkaResponseDto(UUID.randomUUID(), "TICKET_CREADO",
                "2026-01-01T00:00:00Z", 7L, "TCK-2026-000007", "t - d", null, null, null,
                com.trazabilidad.common.enums.EstadoTicket.PENDIENTE, null, 0L);

        consumer.onEvent(event, ack);

        verify(processedRepo, never()).saveAndFlush(any());
        verifyNoInteractions(ticketService);
        verify(ack).acknowledge();
    }

    @Test
    @DisplayName("Si el ticket ya no existe se ackea sin relanzar la excepción")
    void ticketInexistente() {
        Acknowledgment ack = mock(Acknowledgment.class);
        when(ticketService.aplicarDecision(anyLong(), any(), any(), any(), any()))
                .thenThrow(new EntityNotFoundException("no existe"));

        assertThatCode(() -> consumer.onEvent(clasificacion(UUID.randomUUID()), ack))
                .doesNotThrowAnyException();

        verify(ack).acknowledge();
    }
}
