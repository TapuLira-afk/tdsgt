package com.tickets.service.application.services;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tickets.service.application.usecases.HistorialService;
import com.tickets.service.application.usecases.TicketCodeFactory;
import com.tickets.service.application.usecases.TicketService;
import com.tickets.service.application.utils.KafkaEventFactory;
import com.tickets.service.infraestructure.repository.OutboxEventRepository;
import com.tickets.service.infraestructure.repository.TicketRepository;
import com.tickets.service.model.OutboxEvent;
import com.tickets.service.model.Ticket;
import com.tickets.service.model.valueObject.OutboxStatus;
import com.trazabilidad.common.dto.KafkaResponseDto;
import com.trazabilidad.common.enums.EstadoTicket;
import com.trazabilidad.common.enums.EventType;

import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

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
                .urgencia(request.getUrgencia())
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
            throw new IllegalArgumentException("El id del ticket no puede ser null");
        }

        Ticket existing = ticketRepository.findActivoById(ticket.getId())
                .orElseThrow(() -> new EntityNotFoundException("Ticket " + ticket.getId() + " no encontrado"));

        existing.setTitulo(ticket.getTitulo());
        existing.setDescripcion(ticket.getDescripcion());
        existing.setUrgencia(ticket.getUrgencia());
        existing.setFechaActualizacion(Instant.now());

        Ticket guardado = ticketRepository.save(existing);

        // Nota: Aquí también tendrías que pasar un Long si lo tuvieras, o null
        historialService.registrarCambioManual(ticket.getId(), null);
        enviarEvento(guardado, EventType.TICKET_ACTUALIZADO_MANUAL);

        return guardado;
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
                .orElseThrow(() -> new EntityNotFoundException("Ticket " + id + " no encontrado"));

        if (existing.isEliminado()) {
            log.debug("El ticket {} ya estaba eliminado, se ignora", id);
            return;
        }

        EstadoTicket estadoAnterior = existing.getEstado();
        existing.eliminar(usuario);
        historialService.registrarEliminacion(id, estadoAnterior);
        log.info("Ticket {} eliminado por {}", id, usuario);
    }

    @Override
    @Transactional
    public Ticket aplicarDecision(Long ticketId, String categoria, Integer urgencia, java.math.BigDecimal probabilidad,
            String decisionId) {
        Ticket ticket = ticketRepository.findActivoById(ticketId)
                .orElseThrow(() -> new EntityNotFoundException("Ticket " + ticketId + " no encontrado"));

        String categoriaAnterior = ticket.getCategoria();
        Integer urgenciaAnterior = ticket.getUrgencia();

        String categoriaNormalizada = categoria == null ? null : categoria.trim().toUpperCase(java.util.Locale.ROOT);

        ticket.clasificar(categoriaNormalizada, urgencia, probabilidad, decisionId);
        ticket.marcarProcesado();

        Ticket guardado = ticketRepository.save(ticket);
        historialService.registrarClasificacion(ticketId, categoriaAnterior, urgenciaAnterior);

        return guardado;
    }

    // =======================================================================
    // NUEVO MÉTODO: Aplicar Corrección Manual
    // =======================================================================
    @Override
    @Transactional
    public void aplicarCorreccion(Long ticketId, String nuevaCategoria, Integer nuevaUrgencia, String decisionId) {
        log.info("Aplicando corrección en TicketService para el ticket {}", ticketId);

        Ticket ticket = ticketRepository.findActivoById(ticketId)
                .orElseThrow(() -> new EntityNotFoundException("Ticket " + ticketId + " no encontrado"));

        String categoriaAnterior = ticket.getCategoria();
        Integer urgenciaAnterior = ticket.getUrgencia();

        // Normalizamos la nueva categoría para mantener la consistencia (SOPORTE,
        // VENTAS, etc.)
        String categoriaNormalizada = nuevaCategoria == null ? null
                : nuevaCategoria.trim().toUpperCase(java.util.Locale.ROOT);

        // Actualizamos los campos del ticket
        ticket.setCategoria(categoriaNormalizada);
        if (nuevaUrgencia != null) {
            ticket.setUrgencia(nuevaUrgencia);
        }

        // Actualizamos la fecha y el ID de la decisión (para trazabilidad)
        ticket.setFechaActualizacion(Instant.now());
        if (decisionId != null) {
            ticket.setDecisionId(decisionId);
        }

        // Guardamos en base de datos
        ticketRepository.save(ticket);

        // CORREGIDO AQUÍ: El segundo parámetro es Long (operadorId), pasamos null
        // porque la corrección viene de un proceso asíncrono.
        historialService.registrarCambioManual(ticketId, null);

        log.info("Ticket {} corregido. Categoría: {} -> {}, Urgencia: {} -> {}",
                ticketId, categoriaAnterior, categoriaNormalizada, urgenciaAnterior, nuevaUrgencia);

        // NOTA: No emitimos otro evento TICKET_CORREGIDO aquí para evitar bucles.
    }

    /**
     * Persiste el evento en el outbox. Si falla la serialización se rompe la
     * transacción: es preferible no crear el ticket a crearlo sin evento.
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
            throw new IllegalStateException("Error serializando el evento " + tipo, e);
        }
    }
}