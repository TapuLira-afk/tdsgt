package com.tickets.service.application.utils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.tickets.service.application.utils.KafkaEventFactory;
import com.tickets.service.model.Ticket;
import com.trazabilidad.common.dto.KafkaResponseDto;
import com.trazabilidad.common.enums.EventType;

import java.math.BigDecimal;

import com.trazabilidad.common.enums.EstadoTicket;

class KafkaEventFactoryTest {

    private KafkaEventFactory factory;

    @BeforeEach
    void setUp() {
        factory = new KafkaEventFactory();
    }

    @Test
    void buildEvent_shouldMapAllFieldsFromTicket() {
        Ticket ticket = mock(Ticket.class);
        when(ticket.getId()).thenReturn(101L);
        when(ticket.getCodigo()).thenReturn("TCK-2024-000001");
        when(ticket.getTitulo()).thenReturn("Titulo");
        when(ticket.getDescripcion()).thenReturn("Descripcion");
        when(ticket.getCategoria()).thenReturn("CAT");
        when(ticket.getUrgencia()).thenReturn(3);
        when(ticket.getProbabilidad()).thenReturn(new BigDecimal("0.85"));
        when(ticket.getEstado()).thenReturn(EstadoTicket.PROCESADO);
        when(ticket.getDecisionId()).thenReturn("dec-123");
        when(ticket.getVersion()).thenReturn(7L);

        EventType tipo = EventType.values()[0];

        KafkaResponseDto dto = factory.buildEvent(ticket, tipo);

        assertNotNull(dto);
        assertNotNull(dto.eventId());
        assertEquals(tipo.name(), dto.eventType());
        assertNotNull(dto.occurredAt());
        assertDoesNotThrow(() -> Instant.parse(dto.occurredAt()));

        assertEquals(101L, dto.ticketId());
        assertEquals("TCK-2024-000001", dto.codigo());
        assertEquals("Titulo - Descripcion", dto.tituloDescripcion());
        assertEquals("CAT", dto.categoria());
        assertEquals(3, dto.urgencia());
        assertEquals(new BigDecimal("0.85"), dto.probabilidad());
        assertEquals(EstadoTicket.PROCESADO, dto.estado());
        assertEquals("dec-123", dto.decisionId());
        assertEquals(7L, dto.version());
    }

    @Test
    void buildEvent_shouldConcatenateTituloAndDescripcionWithSeparator() {
        Ticket ticket = mock(Ticket.class);
        when(ticket.getTitulo()).thenReturn("Fallo login");
        when(ticket.getDescripcion()).thenReturn("No permite acceder");

        KafkaResponseDto dto = factory.buildEvent(ticket, EventType.values()[0]);

        assertEquals("Fallo login - No permite acceder", dto.tituloDescripcion());
    }

    @Test
    void buildEvent_shouldGenerateUniqueEventIdsAcrossInvocations() {
        Ticket ticket = mock(Ticket.class);
        when(ticket.getTitulo()).thenReturn("T");
        when(ticket.getDescripcion()).thenReturn("D");

        KafkaResponseDto dto1 = factory.buildEvent(ticket, EventType.values()[0]);
        KafkaResponseDto dto2 = factory.buildEvent(ticket, EventType.values()[0]);

        assertNotEquals(dto1.eventId(), dto2.eventId());
    }

    @Test
    void buildEvent_shouldUseProvidedEventTypeName() {
        Ticket ticket = mock(Ticket.class);
        when(ticket.getTitulo()).thenReturn("T");
        when(ticket.getDescripcion()).thenReturn("D");

        for (EventType tipo : EventType.values()) {
            KafkaResponseDto dto = factory.buildEvent(ticket, tipo);
            assertEquals(tipo.name(), dto.eventType());
        }
    }

    @Test
    void buildEvent_shouldGenerateOccurredAtCloseToNow() {
        Ticket ticket = mock(Ticket.class);
        when(ticket.getTitulo()).thenReturn("T");
        when(ticket.getDescripcion()).thenReturn("D");

        Instant before = Instant.now().minusSeconds(1);
        KafkaResponseDto dto = factory.buildEvent(ticket, EventType.values()[0]);
        Instant after = Instant.now().plusSeconds(1);

        Instant ts = Instant.parse(dto.occurredAt());
        assertFalse(ts.isBefore(before));
        assertFalse(ts.isAfter(after));
    }

    @Test
    void buildEvent_shouldBuildValidDtoWhenOnlyTituloAndDescripcionAreSet() {
        Ticket ticket = mock(Ticket.class);
        when(ticket.getTitulo()).thenReturn("Titulo");
        when(ticket.getDescripcion()).thenReturn("Desc");

        KafkaResponseDto dto = factory.buildEvent(ticket, EventType.values()[0]);

        // Lo único que depende de titulo/descripcion
        assertEquals("Titulo - Desc", dto.tituloDescripcion());

        // Metadatos generados por el factory: nunca son null
        assertNotNull(dto.eventId());
        assertNotNull(dto.eventType());
        assertNotNull(dto.occurredAt());
        assertDoesNotThrow(() -> Instant.parse(dto.occurredAt()));

        // El resto refleja el estado del Ticket mockeado.
        // No aserimos null/0 aquí porque depende de si el getter es primitivo o
        // referencia.
    }
}