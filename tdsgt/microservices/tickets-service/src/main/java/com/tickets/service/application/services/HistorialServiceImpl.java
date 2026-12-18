package com.tickets.service.application.services;

import java.util.List;

import org.springframework.stereotype.Service;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.annotation.Transactional;

import com.tickets.service.application.usecases.HistorialService;
import com.tickets.service.infraestructure.adapters.dto.in.HistorialResponseDto;
import com.tickets.service.infraestructure.adapters.mapper.HistorialMapper;
import com.tickets.service.infraestructure.repository.TicketHistorialRepository;
import com.tickets.service.infraestructure.repository.TicketRepository;
import com.tickets.service.model.Ticket;
import com.tickets.service.model.TicketHistorial;
import com.trazabilidad.common.enums.EstadoTicket;
import com.tickets.service.model.valueObject.OrigenCambio;

import java.time.Instant;

@Slf4j
@Service
@RequiredArgsConstructor
public class HistorialServiceImpl implements HistorialService {

    private final TicketHistorialRepository historialRepository;
    private final TicketRepository ticketRepository;
    private final HistorialMapper historialMapper;

    // ---------- Lectura ----------

    @Override
    @Transactional(readOnly = true)
    public List<HistorialResponseDto> obtenerHistorial(Long ticketId) {
        verificarTicketExiste(ticketId);
        return historialMapper.toResponseList(
                historialRepository.findByTicketIdOrderByFechaCambioAsc(ticketId));
    }

    @Override
    @Transactional(readOnly = true)
    public HistorialResponseDto obtenerUltimoCambio(Long ticketId) {
        verificarTicketExiste(ticketId);
        return historialRepository
                .findFirstByTicketIdOrderByFechaCambioDesc(ticketId)
                .map(historialMapper::toResponse)
                .orElseThrow(() -> new EntityNotFoundException(
                        "El ticket " + ticketId + " no tiene historial"));
    }

    // ---------- Escritura (invocadas por TicketService) ----------

    @Override
    @Transactional
    public void registrarCreacion(Long ticketId) {
        historialRepository.save(TicketHistorial.builder()
                .ticketId(ticketId)
                .estadoNuevo(EstadoTicket.PENDIENTE)
                .origen(OrigenCambio.CREACION)
                .fechaCambio(Instant.now())
                .build());
    }

    @Override
    @Transactional
    public void registrarClasificacion(Long ticketId, String categoriaAnterior, Integer urgenciaAnterior) {
        Ticket ticket = ticketRepository.findByIdIncludingDeleted(ticketId)
                .orElseThrow(() -> new EntityNotFoundException("Ticket no encontrado"));

        if (ticket.getEstado() == EstadoTicket.ELIMINADO) {
            log.warn("Se ignora clasificación para ticket {} en estado {}", ticketId, ticket.getEstado());
            return;
        }

        historialRepository.save(TicketHistorial.builder()
                .ticketId(ticketId)
                .estadoNuevo(ticket.getEstado())
                .categoriaAnterior(categoriaAnterior)
                .categoriaNueva(ticket.getCategoria())
                .urgenciaAnterior(urgenciaAnterior)
                .urgenciaNueva(ticket.getUrgencia())
                .origen(OrigenCambio.DECISION)
                .fechaCambio(Instant.now())
                .build());
    }

    @Override
    @Transactional
    public void registrarCambioManual(Long ticketId, Long operadorId) {
        Ticket ticket = ticketRepository.findByIdIncludingDeleted(ticketId)
                .orElseThrow(() -> new EntityNotFoundException("Ticket no encontrado"));

        if (ticket.getEstado() == EstadoTicket.ELIMINADO) {
            log.warn("Se ignora cambio manual para ticket {} en estado {}", ticketId, ticket.getEstado());
            return;
        }

        historialRepository.save(TicketHistorial.builder()
                .ticketId(ticketId)
                .estadoNuevo(ticket.getEstado())
                .origen(OrigenCambio.MANUAL)
                .fechaCambio(Instant.now())
                .build());
    }

    @Override
    @Transactional
    public void registrarEliminacion(Long ticketId, EstadoTicket estadoAnterior) {
        historialRepository.save(TicketHistorial.builder()
                .ticketId(ticketId)
                .estadoAnterior(estadoAnterior)
                .estadoNuevo(EstadoTicket.ELIMINADO)
                .origen(OrigenCambio.MANUAL)
                .fechaCambio(Instant.now())
                .build());
        log.info("Ticket {} eliminado", ticketId);
    }

    // ---------- Helpers ----------

    private void verificarTicketExiste(Long ticketId) {
        // existsById incluye tickets soft-deleted: la fila sigue existiendo,
        // y queremos permitir consultar el historial de un ticket eliminado.
        if (!ticketRepository.existsById(ticketId)) {
            throw new EntityNotFoundException("Ticket no encontrado: " + ticketId);
        }
    }
}