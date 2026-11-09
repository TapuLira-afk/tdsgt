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
import com.trazabilidad.common.enums.EstadoTicket;
import jakarta.persistence.EntityNotFoundException;
import static org.mockito.ArgumentMatchers.eq;
import java.util.List;
import java.util.UUID;
import org.mockito.InjectMocks;
import com.trazabilidad.common.dto.KafkaResponseDto;
import com.trazabilidad.common.enums.EventType;

@ExtendWith(MockitoExtension.class)
class TicketServiceImplTest {

    @Mock
    TicketRepository ticketRepository;
    @Mock
    OutboxEventRepository outboxRepository;
    @Mock
    TicketCodeFactory codeFactory;
    @Mock
    KafkaEventFactory eventFactory;
    @Mock
    HistorialService historialService;
    @Mock
    ObjectMapper objectMapper;

    @InjectMocks
    TicketServiceImpl service;

    // =========================================================
    // crearTicket
    // =========================================================

    @Test
    void crearTicket_guardaYDevuelveConDatosYEstadoInicial() throws Exception {
        Ticket request = Ticket.builder()
                .titulo("no puedo entrar")
                .descripcion("detalle")
                .urgencia(3)
                .build();

        Ticket guardado = ticketGuardado(1L);
        when(codeFactory.generarCodigo()).thenReturn("TCK-0001");
        when(ticketRepository.save(any(Ticket.class))).thenReturn(guardado);
        stubEnvioEventoOk();

        Ticket result = service.crearTicket(request);

        assertThat(result).isSameAs(guardado);

        ArgumentCaptor<Ticket> captor = ArgumentCaptor.forClass(Ticket.class);
        verify(ticketRepository).save(captor.capture());
        Ticket aGuardar = captor.getValue();
        assertThat(aGuardar.getCodigo()).isEqualTo("TCK-0001");
        assertThat(aGuardar.getTitulo()).isEqualTo("no puedo entrar");
        assertThat(aGuardar.getDescripcion()).isEqualTo("detalle");
        assertThat(aGuardar.getUrgencia()).isEqualTo(3);
        assertThat(aGuardar.getEstado()).isEqualTo(EstadoTicket.PENDIENTE);

        verify(historialService).registrarCreacion(1L);
        verify(outboxRepository).save(any(OutboxEvent.class));
    }

    @Test
    void crearTicket_falloAlSerializar_rompeTransaccionYNoDevuelve() throws Exception {
        Ticket request = Ticket.builder().titulo("x").build();
        Ticket guardado = ticketGuardado(1L);

        when(codeFactory.generarCodigo()).thenReturn("TCK-0001");
        when(ticketRepository.save(any(Ticket.class))).thenReturn(guardado);
        when(eventFactory.buildEvent(eq(guardado), eq(EventType.TICKET_CREADO)))
                .thenReturn(evento());
        when(objectMapper.writeValueAsString(any()))
                .thenThrow(new RuntimeException("boom json"));

        assertThatThrownBy(() -> service.crearTicket(request))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Error serializando el evento TICKET_CREADO");

        verify(historialService).registrarCreacion(1L);
        verify(outboxRepository, never()).save(any());
    }

    // =========================================================
    // obtenerTicket
    // =========================================================

    @Test
    void obtenerTicket_delegaEnRepositorio() {
        Ticket t = ticketGuardado(7L);
        when(ticketRepository.findActivoById(7L)).thenReturn(Optional.of(t));

        assertThat(service.obtenerTicket(7L)).contains(t);
    }

    @Test
    void obtenerTicket_noExiste_devuelveOptionalVacio() {
        when(ticketRepository.findActivoById(99L)).thenReturn(Optional.empty());

        assertThat(service.obtenerTicket(99L)).isEmpty();
    }

    // =========================================================
    // actualizarTicket
    // =========================================================

    @Test
    void actualizarTicket_idNulo_lanzaIllegalArgument() {
        Ticket req = Ticket.builder().titulo("x").build();

        assertThatThrownBy(() -> service.actualizarTicket(req))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("id del ticket no puede ser null");

        verifyNoInteractions(ticketRepository, historialService);
    }

    @Test
    void actualizarTicket_noExiste_lanzaEntityNotFound() {
        Ticket req = Ticket.builder().id(1L).build();
        when(ticketRepository.findActivoById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.actualizarTicket(req))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("Ticket 1 no encontrado");
    }

    @Test
    void actualizarTicket_actualizaCamposYEnviaEvento() throws Exception {
        Ticket req = Ticket.builder()
                .id(1L).titulo("nuevo").descripcion("d").urgencia(5)
                .build();
        Ticket existing = ticketGuardado(1L);
        when(ticketRepository.findActivoById(1L)).thenReturn(Optional.of(existing));
        when(ticketRepository.save(existing)).thenReturn(existing);
        stubEnvioEventoOk();

        Ticket result = service.actualizarTicket(req);

        assertThat(result).isSameAs(existing);
        assertThat(existing.getTitulo()).isEqualTo("nuevo");
        assertThat(existing.getDescripcion()).isEqualTo("d");
        assertThat(existing.getUrgencia()).isEqualTo(5);
        assertThat(existing.getFechaActualizacion()).isNotNull();

        verify(historialService).registrarCambioManual(1L, null);
        verify(eventFactory).buildEvent(eq(existing), eq(EventType.TICKET_ACTUALIZADO_MANUAL));
        verify(outboxRepository).save(any(OutboxEvent.class));
    }

    // =========================================================
    // obtenerTodosTickets
    // =========================================================

    @Test
    void obtenerTodosTickets_delegaEnRepositorio() {
        List<Ticket> tickets = List.of(ticketGuardado(1L), ticketGuardado(2L));
        when(ticketRepository.findAllActivos()).thenReturn(tickets);

        assertThat(service.obtenerTodosTickets()).isEqualTo(tickets);
    }

    // =========================================================
    // deleteTicket
    // =========================================================

    @Test
    void deleteTicket_noExiste_lanzaEntityNotFound() {
        when(ticketRepository.findByIdIncludingDeleted(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.deleteTicket(9L, "user"))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("Ticket 9 no encontrado");
    }

    @Test
    void deleteTicket_yaEliminado_noHaceNada() {
        // ✅ Usa eliminar() en lugar de setEliminado(true)
        Ticket t = ticketGuardado(1L);
        t.eliminar("otro-user");
        when(ticketRepository.findByIdIncludingDeleted(1L)).thenReturn(Optional.of(t));

        service.deleteTicket(1L, "user");

        verify(historialService, never()).registrarEliminacion(any(), any());
    }

    @Test
    void deleteTicket_activo_marcaEliminadoYRegistraHistorial() {
        Ticket t = ticketGuardado(1L);
        t.setEstado(EstadoTicket.PENDIENTE);
        when(ticketRepository.findByIdIncludingDeleted(1L)).thenReturn(Optional.of(t));

        service.deleteTicket(1L, "user");

        // ✅ isEliminado() se cumple porque eliminar() setea deletedAt
        assertThat(t.isEliminado()).isTrue();
        assertThat(t.getEstado()).isEqualTo(EstadoTicket.ELIMINADO);
        verify(historialService).registrarEliminacion(1L, EstadoTicket.PENDIENTE);
    }

    // =========================================================
    // aplicarDecision
    // =========================================================

    @Test
    void aplicarDecision_noExiste_lanzaEntityNotFound() {
        when(ticketRepository.findActivoById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.aplicarDecision(1L, "SOPORTE", 3, BigDecimal.valueOf(0.9), "dec"))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void aplicarDecision_normalizaCategoriaYGuarda() {
        Ticket t = ticketGuardado(1L);
        t.setEstado(EstadoTicket.PENDIENTE);
        when(ticketRepository.findActivoById(1L)).thenReturn(Optional.of(t));
        when(ticketRepository.save(t)).thenReturn(t);

        Ticket result = service.aplicarDecision(
                1L, "  soporte ", 3, BigDecimal.valueOf(0.9), "dec-42");

        assertThat(result).isSameAs(t);
        assertThat(t.getCategoria()).isEqualTo("SOPORTE");
        assertThat(t.getUrgencia()).isEqualTo(3);
        assertThat(t.getEstado()).isEqualTo(EstadoTicket.PROCESADO);
        assertThat(t.getFechaProcesado()).isNotNull();

        verify(historialService).registrarClasificacion(1L, null, null);
    }

    @Test
    void aplicarDecision_categoriaNula_sePreserva() {
        Ticket t = ticketGuardado(1L);
        t.setCategoria("VENTAS");
        t.setUrgencia(2);
        when(ticketRepository.findActivoById(1L)).thenReturn(Optional.of(t));
        when(ticketRepository.save(t)).thenReturn(t);

        service.aplicarDecision(1L, null, null, null, "dec");

        verify(historialService).registrarClasificacion(1L, "VENTAS", 2);
    }

    // =========================================================
    // helpers
    // =========================================================

    /**
     * Ticket NO eliminado (deletedAt == null) y en estado PENDIENTE.
     * isEliminado() devuelve false por construcción.
     */
    private Ticket ticketGuardado(Long id) {
        Ticket t = new Ticket();
        t.setId(id);
        t.setEstado(EstadoTicket.PENDIENTE);
        // ❌ t.setEliminado(false); ← no existe, y no hace falta: deletedAt = null por
        // defecto
        return t;
    }

    private KafkaResponseDto evento() {
        return KafkaResponseDto.builder()
                .eventId(UUID.randomUUID())
                .eventType(EventType.TICKET_CREADO.name())
                .occurredAt(Instant.now().toString())
                .build();
    }

    private void stubEnvioEventoOk() throws Exception {
        when(eventFactory.buildEvent(any(Ticket.class), any(EventType.class)))
                .thenReturn(evento());
        when(objectMapper.writeValueAsString(any())).thenReturn("{}");
        when(outboxRepository.save(any(OutboxEvent.class)))
                .thenAnswer(inv -> inv.getArgument(0));
    }
}