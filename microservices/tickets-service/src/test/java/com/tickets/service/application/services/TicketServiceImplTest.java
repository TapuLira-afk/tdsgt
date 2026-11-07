package com.tickets.service.application.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tickets.service.application.usecases.HistorialService;
import com.tickets.service.application.usecases.TicketCodeFactory;
import com.tickets.service.application.utils.KafkaEventFactory;
import com.tickets.service.infraestructure.repository.OutboxEventRepository;
import com.tickets.service.infraestructure.repository.TicketRepository;
import com.tickets.service.model.OutboxEvent;
import com.tickets.service.model.Ticket;
import com.tickets.service.model.valueObject.OutboxStatus;
import com.trazabilidad.common.enums.EstadoTicket;

import jakarta.persistence.EntityNotFoundException;

@ExtendWith(MockitoExtension.class)
class TicketServiceImplTest {

    @Mock
    private TicketRepository ticketRepository;
    @Mock
    private OutboxEventRepository outboxRepository;
    @Mock
    private TicketCodeFactory codeFactory;
    @Mock
    private HistorialService historialService;

    private TicketServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new TicketServiceImpl(
                ticketRepository,
                outboxRepository,
                codeFactory,
                new KafkaEventFactory(),
                historialService,
                new ObjectMapper());
    }

    @Test
    @DisplayName("crearTicket genera código, guarda historial y encola evento en el outbox")
    void crearTicket() {
        when(codeFactory.generarCodigo()).thenReturn("TCK-2026-000001");
        when(ticketRepository.save(any(Ticket.class))).thenAnswer(inv -> {
            Ticket t = inv.getArgument(0);
            t.setId(42L);
            return t;
        });

        Ticket saved = service.crearTicket(Ticket.builder()
                .titulo("No puedo entrar")
                .descripcion("El portal da error 500")
                .urgencia(2)
                .build());

        assertThat(saved.getId()).isEqualTo(42L);
        assertThat(saved.getCodigo()).isEqualTo("TCK-2026-000001");
        assertThat(saved.getEstado()).isEqualTo(EstadoTicket.PENDIENTE);

        verify(historialService).registrarCreacion(42L);

        ArgumentCaptor<OutboxEvent> captor = ArgumentCaptor.forClass(OutboxEvent.class);
        verify(outboxRepository).save(captor.capture());
        OutboxEvent event = captor.getValue();
        assertThat(event.getStatus()).isEqualTo(OutboxStatus.PENDIENTE);
        assertThat(event.getEventType()).isEqualTo("TICKET_CREADO");
        assertThat(event.getAggregateId()).isEqualTo(42L);
        assertThat(event.getPayload()).contains("\"eventId\"").contains("TCK-2026-000001");
    }

    @Test
    @DisplayName("actualizarTicket copia los campos permitidos y publica el evento")
    void actualizarTicket() {
        Ticket existing = Ticket.builder()
                .id(7L)
                .codigo("TCK-2026-000007")
                .titulo("Viejo")
                .descripcion("Vieja")
                .estado(EstadoTicket.PENDIENTE)
                .build();
        when(ticketRepository.findActivoById(7L)).thenReturn(Optional.of(existing));
        when(ticketRepository.save(any(Ticket.class))).thenAnswer(inv -> inv.getArgument(0));

        Ticket cambios = Ticket.builder().id(7L).titulo("Nuevo").descripcion("Nueva").urgencia(4).build();
        Ticket updated = service.actualizarTicket(cambios);

        assertThat(updated.getTitulo()).isEqualTo("Nuevo");
        assertThat(updated.getDescripcion()).isEqualTo("Nueva");
        assertThat(updated.getUrgencia()).isEqualTo(4);
        assertThat(updated.getCodigo()).isEqualTo("TCK-2026-000007");
        assertThat(updated.getFechaActualizacion()).isNotNull();
        verify(historialService).registrarCambioManual(7L, null);
        verify(outboxRepository).save(any(OutboxEvent.class));
    }

    @Test
    @DisplayName("actualizarTicket lanza EntityNotFoundException si no existe")
    void actualizarTicketNoExiste() {
        when(ticketRepository.findActivoById(99L)).thenReturn(Optional.empty());

        Ticket cambios = Ticket.builder().id(99L).titulo("x").descripcion("y").build();

        assertThatThrownBy(() -> service.actualizarTicket(cambios))
                .isInstanceOf(EntityNotFoundException.class);
        verify(ticketRepository, never()).save(any());
    }

    @Test
    @DisplayName("deleteTicket es idempotente y no vuelve a guardar si ya estaba borrado")
    void deleteTicketIdempotente() {
        Ticket eliminado = Ticket.builder().id(3L).estado(EstadoTicket.ELIMINADO).build();
        eliminado.setDeletedAt(Instant.now());
        when(ticketRepository.findByIdIncludingDeleted(3L)).thenReturn(Optional.of(eliminado));

        service.deleteTicket(3L, "sistema");

        verifyNoInteractions(historialService);
        verify(ticketRepository, never()).save(any());
    }

    @Test
    @DisplayName("aplicarDecision clasifica, marca PROCESADO y registra el cambio")
    void aplicarDecision() {
        Ticket ticket = Ticket.builder()
                .id(5L)
                .codigo("TCK-2026-000005")
                .titulo("t")
                .descripcion("d")
                .categoria("SOPORTE")
                .urgencia(1)
                .estado(EstadoTicket.PENDIENTE)
                .build();
        when(ticketRepository.findActivoById(5L)).thenReturn(Optional.of(ticket));
        when(ticketRepository.save(any(Ticket.class))).thenAnswer(inv -> inv.getArgument(0));

        Ticket resultado = service.aplicarDecision(5L, "FACTURACION", 4, new BigDecimal("0.91"), "dec-1");

        assertThat(resultado.getCategoria()).isEqualTo("FACTURACION");
        assertThat(resultado.getUrgencia()).isEqualTo(4);
        assertThat(resultado.getProbabilidad()).isEqualByComparingTo("0.91");
        assertThat(resultado.getDecisionId()).isEqualTo("dec-1");
        assertThat(resultado.getEstado()).isEqualTo(EstadoTicket.PROCESADO);
        verify(historialService).registrarClasificacion(5L, "SOPORTE", 1);
    }
}
