package com.tickets.service.application.usecases;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import com.tickets.service.model.Ticket;

public interface TicketService {

    Ticket crearTicket(Ticket ticket);

    Optional<Ticket> obtenerTicket(Long id);

    Ticket actualizarTicket(Ticket ticket);

    List<Ticket> obtenerTodosTickets();

    void deleteTicket(Long id, String usuario);

    /**
     * Aplica la clasificación devuelta por el servicio de decisiones.
     */
    Ticket aplicarDecision(Long ticketId, String categoria, Integer urgencia, BigDecimal probabilidad,
            String decisionId);

    void aplicarCorreccion(Long ticketId, String nuevaCategoria, Integer nuevaUrgencia, String decisionId);
}
