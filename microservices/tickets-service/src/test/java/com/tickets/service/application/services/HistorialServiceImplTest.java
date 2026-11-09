package com.tickets.service.application.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.tickets.service.infraestructure.adapters.dto.in.HistorialResponseDto;
import com.tickets.service.infraestructure.adapters.mapper.HistorialMapper;
import com.tickets.service.infraestructure.repository.TicketHistorialRepository;
import com.tickets.service.infraestructure.repository.TicketRepository;
import com.tickets.service.model.Ticket;
import com.tickets.service.model.TicketHistorial;
import com.tickets.service.model.valueObject.OrigenCambio;
import com.trazabilidad.common.enums.EstadoTicket;

import jakarta.persistence.EntityNotFoundException;

@ExtendWith(MockitoExtension.class)
class HistorialServiceImplTest {

    @Mock
    TicketHistorialRepository historialRepository;
    @Mock
    TicketRepository ticketRepository;
    @Mock
    HistorialMapper historialMapper;

    @InjectMocks
    HistorialServiceImpl service;

    // =========================================================
    // obtenerHistorial
    // =========================================================

    @Test
    void obtenerHistorial_ticketNoExiste_lanzaEntityNotFound() {
        when(ticketRepository.existsById(1L)).thenReturn(false);

        assertThatThrownBy(() -> service.obtenerHistorial(1L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("Ticket no encontrado: 1");

        verifyNoInteractions(historialRepository, historialMapper);
    }

    @Test
    void obtenerHistorial_existe_devuelveMapeados() {
        when(ticketRepository.existsById(1L)).thenReturn(true);
        TicketHistorial h1 = new TicketHistorial();
        when(historialRepository.findByTicketIdOrderByFechaCambioAsc(1L)).thenReturn(List.of(h1));

        // ✅ mock del record — solo verificamos identidad
        HistorialResponseDto dto = mock(HistorialResponseDto.class);
        when(historialMapper.toResponseList(List.of(h1))).thenReturn(List.of(dto));

        List<HistorialResponseDto> result = service.obtenerHistorial(1L);

        assertThat(result).containsExactly(dto);
    }

    // =========================================================
    // obtenerUltimoCambio
    // =========================================================

    @Test
    void obtenerUltimoCambio_ticketNoExiste_lanzaEntityNotFound() {
        when(ticketRepository.existsById(1L)).thenReturn(false);

        assertThatThrownBy(() -> service.obtenerUltimoCambio(1L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("Ticket no encontrado: 1");
    }

    @Test
    void obtenerUltimoCambio_sinCambios_lanzaEntityNotFoundConMensajeDistinto() {
        when(ticketRepository.existsById(1L)).thenReturn(true);
        when(historialRepository.findFirstByTicketIdOrderByFechaCambioDesc(1L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.obtenerUltimoCambio(1L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("no tiene historial");
    }

    @Test
    void obtenerUltimoCambio_conCambio_devuelveMapeado() {
        when(ticketRepository.existsById(1L)).thenReturn(true);
        TicketHistorial h = new TicketHistorial();
        when(historialRepository.findFirstByTicketIdOrderByFechaCambioDesc(1L))
                .thenReturn(Optional.of(h));

        // ✅ mock del record
        HistorialResponseDto dto = mock(HistorialResponseDto.class);
        when(historialMapper.toResponse(h)).thenReturn(dto);

        assertThat(service.obtenerUltimoCambio(1L)).isSameAs(dto);
    }

    // =========================================================
    // registrarCreacion
    // =========================================================

    @Test
    void registrarCreacion_guardaHistorialConEstadoPendiente() {
        service.registrarCreacion(42L);

        ArgumentCaptor<TicketHistorial> captor = ArgumentCaptor.forClass(TicketHistorial.class);
        verify(historialRepository).save(captor.capture());
        TicketHistorial h = captor.getValue();
        assertThat(h.getTicketId()).isEqualTo(42L);
        assertThat(h.getEstadoNuevo()).isEqualTo(EstadoTicket.PENDIENTE);
        assertThat(h.getOrigen()).isEqualTo(OrigenCambio.CREACION);
        assertThat(h.getFechaCambio()).isNotNull();
    }

    // =========================================================
    // registrarClasificacion
    // =========================================================

    @Test
    void registrarClasificacion_ticketNoExiste_lanzaEntityNotFound() {
        when(ticketRepository.findByIdIncludingDeleted(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.registrarClasificacion(1L, null, null))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("Ticket no encontrado");

        verify(historialRepository, never()).save(any());
    }

    @Test
    void registrarClasificacion_ticketEliminado_ignoraSinGuardar() {
        Ticket t = new Ticket();
        t.setEstado(EstadoTicket.ELIMINADO);
        when(ticketRepository.findByIdIncludingDeleted(1L)).thenReturn(Optional.of(t));

        service.registrarClasificacion(1L, "SOPORTE", 3);

        verify(historialRepository, never()).save(any());
    }

    @Test
    void registrarClasificacion_ticketActivo_guardaConAnterioresYNuevos() {
        Ticket t = new Ticket();
        t.setEstado(EstadoTicket.PROCESADO);
        t.setCategoria("VENTAS");
        t.setUrgencia(4);
        when(ticketRepository.findByIdIncludingDeleted(1L)).thenReturn(Optional.of(t));

        service.registrarClasificacion(1L, "SOPORTE", 2);

        ArgumentCaptor<TicketHistorial> captor = ArgumentCaptor.forClass(TicketHistorial.class);
        verify(historialRepository).save(captor.capture());
        TicketHistorial h = captor.getValue();
        assertThat(h.getTicketId()).isEqualTo(1L);
        assertThat(h.getCategoriaAnterior()).isEqualTo("SOPORTE");
        assertThat(h.getCategoriaNueva()).isEqualTo("VENTAS");
        assertThat(h.getUrgenciaAnterior()).isEqualTo(2);
        assertThat(h.getUrgenciaNueva()).isEqualTo(4);
        assertThat(h.getEstadoNuevo()).isEqualTo(EstadoTicket.PROCESADO);
        assertThat(h.getOrigen()).isEqualTo(OrigenCambio.DECISION);
    }

    // =========================================================
    // registrarCambioManual
    // =========================================================

    @Test
    void registrarCambioManual_ticketNoExiste_lanzaEntityNotFound() {
        when(ticketRepository.findByIdIncludingDeleted(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.registrarCambioManual(1L, 9L))
                .isInstanceOf(EntityNotFoundException.class);

        verify(historialRepository, never()).save(any());
    }

    @Test
    void registrarCambioManual_ticketEliminado_ignora() {
        Ticket t = new Ticket();
        t.setEstado(EstadoTicket.ELIMINADO);
        when(ticketRepository.findByIdIncludingDeleted(1L)).thenReturn(Optional.of(t));

        service.registrarCambioManual(1L, 9L);

        verify(historialRepository, never()).save(any());
    }

    @Test
    void registrarCambioManual_activo_guardaConOrigenManual() {
        Ticket t = new Ticket();
        t.setEstado(EstadoTicket.PENDIENTE);
        when(ticketRepository.findByIdIncludingDeleted(1L)).thenReturn(Optional.of(t));

        service.registrarCambioManual(1L, 9L);

        ArgumentCaptor<TicketHistorial> captor = ArgumentCaptor.forClass(TicketHistorial.class);
        verify(historialRepository).save(captor.capture());
        TicketHistorial h = captor.getValue();
        assertThat(h.getOrigen()).isEqualTo(OrigenCambio.MANUAL);
        assertThat(h.getEstadoNuevo()).isEqualTo(EstadoTicket.PENDIENTE);
    }

    // =========================================================
    // registrarEliminacion
    // =========================================================

    @Test
    void registrarEliminacion_guardaConEstadoAnteriorYNuevo() {
        service.registrarEliminacion(1L, EstadoTicket.PROCESADO);

        ArgumentCaptor<TicketHistorial> captor = ArgumentCaptor.forClass(TicketHistorial.class);
        verify(historialRepository).save(captor.capture());
        TicketHistorial h = captor.getValue();
        assertThat(h.getEstadoAnterior()).isEqualTo(EstadoTicket.PROCESADO);
        assertThat(h.getEstadoNuevo()).isEqualTo(EstadoTicket.ELIMINADO);
        assertThat(h.getOrigen()).isEqualTo(OrigenCambio.MANUAL);
    }
}