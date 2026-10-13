package com.tickets.service.application.services;

import com.tickets.infraestructure.repository.TicketRepository;
import com.tickets.service.application.usecases.TicketService;
import com.tickets.service.model.Ticket;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class TicketServiceImpl implements TicketService {
    
    @Autowired
    private TicketRepository ticketRepository;
    
    @Override
    public Ticket crearTicket(Ticket ticket) {
        // Validaciones básicas
        if (ticket.getCodigo() == null || ticket.getCodigo().trim().isEmpty()) {
            throw new IllegalArgumentException("El código del ticket es obligatorio");
        }
        
        if (ticket.getTitulo() == null || ticket.getTitulo().trim().isEmpty()) {
            throw new IllegalArgumentException("El título del ticket es obligatorio");
        }
        
        if (ticket.getDescripcion() == null || ticket.getDescripcion().trim().isEmpty()) {
            throw new IllegalArgumentException("La descripción del ticket es obligatoria");
        }
        
        // Asignar valores por defecto si no están establecidos
        if (ticket.getEstado() == null || ticket.getEstado().trim().isEmpty()) {
            ticket.setEstado("PENDIENTE");
        }
        
        if (ticket.getFechaCreacion() == null) {
            ticket.setFechaCreacion(java.time.Instant.now());
        }
        
        if (ticket.getFechaActualizacion() == null) {
            ticket.setFechaActualizacion(java.time.Instant.now());
        }
        
        // Guardar el ticket
        return ticketRepository.save(ticket);
    }
    
    @Override
    public Optional<Ticket> obtenerTicket(Long id) {
        return ticketRepository.findById(id);
    }
    
    @Override
    public Ticket actualizarTicket(Ticket ticket) {
        // Validaciones básicas
        if (ticket.getId() == null) {
            throw new IllegalArgumentException("El ID del ticket es obligatorio para la actualización");
        }
        
        if (ticket.getTitulo() == null || ticket.getTitulo().trim().isEmpty()) {
            throw new IllegalArgumentException("El título del ticket es obligatorio");
        }
        
        if (ticket.getDescripcion() == null || ticket.getDescripcion().trim().isEmpty()) {
            throw new IllegalArgumentException("La descripción del ticket es obligatoria");
        }
        
        // Actualizar la fecha de actualización
        ticket.setFechaActualizacion(java.time.Instant.now());
        
        // Guardar el ticket actualizado
        return ticketRepository.save(ticket);
    }
    
    @Override
    public List<Ticket> obtenerTodosTickets() {
        return ticketRepository.findAll();
    }
    
    @Override
    public List<Ticket> obtenerTicketsPorEstado(String estado) {
        return ticketRepository.findByEstado(estado);
    }
    
    @Override
    public Optional<Ticket> obtenerTicketPorCodigo(String codigo) {
        return ticketRepository.findByCodigo(codigo);
    }
}