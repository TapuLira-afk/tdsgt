package com.tickets.service.application.usecases;

import com.tickets.service.model.Ticket;
import java.util.List;
import java.util.Optional;

public interface TicketService {
    Ticket crearTicket(Ticket ticket);

    Optional<Ticket> obtenerTicket(Long id);

    Ticket actualizarTicket(Ticket ticket);

    List<Ticket> obtenerTodosTickets();

    void deleteTicket(Long id, String usuario);
}