package com.tickets.service.application.services;

import com.tickets.infraestructure.repository.TicketRepository;
import com.tickets.service.application.usecases.TicketService;
import com.tickets.service.model.Ticket;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service("ticketService")
public class TicketServiceImpl implements TicketService {
    private TicketRepository ticketRepository;

    public TicketServiceImpl(TicketRepository ticketRepository) {
        this.ticketRepository = ticketRepository;
    }

    @Override
    public Ticket crearTicket(Ticket ticket) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'crearTicket'");
    }

    @Override
    public Optional<Ticket> obtenerTicket(Long id) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'obtenerTicket'");
    }

    @Override
    public Ticket actualizarTicket(Ticket ticket) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'actualizarTicket'");
    }

    @Override
    public List<Ticket> obtenerTodosTickets() {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'obtenerTodosTickets'");
    }
    
}