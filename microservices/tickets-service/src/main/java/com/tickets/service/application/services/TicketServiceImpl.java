package com.tickets.service.application.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tickets.service.application.usecases.HistorialService;
import com.tickets.service.application.usecases.TicketCodeFactory;
import com.tickets.service.application.usecases.TicketService;
import com.tickets.service.application.utils.KafkaEventFactory;
import com.tickets.service.infraestructure.adapters.dto.in.KafkaResponseDto;
import com.tickets.service.infraestructure.repository.OutboxEventRepository;
import com.tickets.service.infraestructure.repository.TicketRepository;
import com.tickets.service.model.OutboxEvent;
import com.tickets.service.model.Ticket;
import com.tickets.service.model.valueObject.EstadoTicket;
import com.tickets.service.model.valueObject.EventType;
import com.tickets.service.model.valueObject.OutboxStatus;

import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service("ticketService")
@RequiredArgsConstructor
public class TicketServiceImpl implements TicketService {

    private final TicketRepository ticketRepository;
    private final OutboxEventRepository outboxRepository;
    private final TicketCodeFactory codeFactory;
    private final KafkaEventFactory eventFactory;
    private final HistorialService historialService;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional
    public Ticket crearTicket(Ticket request) {
        Ticket ticket = Ticket.builder()
                .codigo(codeFactory.generarCodigo())
                .titulo(request.getTitulo())
                .descripcion(request.getDescripcion())
                .estado(EstadoTicket.PENDIENTE)
                .build();

        ticket = ticketRepository.save(ticket);

        historialService.registrarCreacion(ticket.getId());

        enviarEvento(ticket, EventType.TICKET_CREADO);

        return ticket;
    }

    @Override
    @Transactional
    public Optional<Ticket> obtenerTicket(Long id) {
        return ticketRepository.findActivoById(id);
    }

    @Override
    @Transactional
    public Ticket actualizarTicket(Ticket ticket) {
        if (ticket.getId() == null) {
            throw new IllegalArgumentException("The ticket id cannot be null");
        }

        Ticket existing = ticketRepository.findActivoById(ticket.getId())
                .orElseThrow(() -> new EntityNotFoundException("Ticket not found"));

        existing.setTitulo(ticket.getTitulo());
        existing.setDescripcion(ticket.getDescripcion());
        existing.setUrgencia(ticket.getUrgencia());
        existing.setFechaActualizacion(Instant.now());

        historialService.registrarCambioManual(ticket.getId(), null);

        enviarEvento(existing, EventType.TICKET_ACTUALIZADO_MANUAL);

        return ticketRepository.save(existing);
    }

    @Override
    @Transactional
    public List<Ticket> obtenerTodosTickets() {
        return ticketRepository.findAllActivos();
    }

    @Override
    @Transactional
    public void deleteTicket(Long id, String usuario) {
        Ticket existing = ticketRepository.findByIdIncludingDeleted(id)
                .orElseThrow(() -> new EntityNotFoundException("Ticket not found"));

        if (existing.isEliminado()) {
            log.debug("Ticket {} ya estaba eliminado, se ignora", id);
            return;
        }

        EstadoTicket estadoAnterior = existing.getEstado();
        existing.eliminar(usuario);
        historialService.registrarEliminacion(id, estadoAnterior);
        log.info("Ticket {} eliminado por {}", id, usuario);
    }

    /**
     * Envía el evento a Kafka de forma tolerante a fallos.
     * Si falla, NO rompe la transacción: el ticket se guarda igualmente.
     */
    private void enviarEvento(Ticket ticket, EventType tipo) {
        try {
            KafkaResponseDto evento = eventFactory.buildEvent(ticket, tipo);

            OutboxEvent outbox = OutboxEvent.builder()
                    .id(evento.eventId())
                    .aggregateType("TICKET")
                    .aggregateId(ticket.getId())
                    .eventType(tipo.name())
                    .payload(objectMapper.writeValueAsString(evento))
                    .status(OutboxStatus.PENDIENTE)
                    .createdAt(Instant.now())
                    .build();

            outboxRepository.save(outbox);
        } catch (Exception e) {
            throw new IllegalStateException("Error serializando evento", e);
        }
    }
}
