package com.tickets.service.application.services;

import com.tickets.infraestructure.repository.TicketRepository;
import com.tickets.service.application.usecases.TicketService;
import com.tickets.service.model.Ticket;

import jakarta.persistence.EntityNotFoundException;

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
        return ticketRepository.save(ticket);
    }

    @Override
    public Optional<Ticket> obtenerTicket(Long id) {
        return ticketRepository.findById(id);
    }

    @Override
    public Ticket actualizarTicket(Ticket ticket) {
        Ticket existing = ticketRepository.findById(ticket.getId())
                .orElseThrow(() -> new EntityNotFoundException("Ticket not found"));

        existing.setTitulo(ticket.getTitulo());
        existing.setDescripcion(ticket.getDescripcion());
        existing.setProbabilidad(ticket.getProbabilidad());

        return ticketRepository.save(existing);
    }

    @Override
    public List<Ticket> obtenerTodosTickets() {
        return ticketRepository.findAll().stream().toList();
    }
    
}