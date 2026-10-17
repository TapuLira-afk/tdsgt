package com.tickets.service.infraestructure.controller;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.tickets.service.application.usecases.TicketService;
import com.tickets.service.infraestructure.adapters.dto.in.TicketResponseDto;
import com.tickets.service.infraestructure.adapters.dto.on.TicketRequestDto;
import com.tickets.service.infraestructure.adapters.mapper.TicketRestMapper;
import com.tickets.service.model.Ticket;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/tickets")
public class TicketController {

    private final TicketService ticketService;
    private final TicketRestMapper ticketRestMapper;

    @GetMapping
    public ResponseEntity<List<TicketResponseDto>> getTickets() {
        List<TicketResponseDto> tickets = ticketRestMapper.toDtoList(ticketService.obtenerTodosTickets());
        return ResponseEntity.ok(tickets);
    }

    @GetMapping("/{id}")
    public ResponseEntity<TicketResponseDto> getTicket(@PathVariable Long id) {
        return ticketService.obtenerTicket(id)
                .map(ticket -> ResponseEntity.ok(ticketRestMapper.toDto(ticket)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<TicketResponseDto> createTicket(@Valid @RequestBody TicketRequestDto createdDto) {
        Ticket saved = ticketService.crearTicket(ticketRestMapper.toDtoTicket(createdDto));
        URI location = URI.create("/api/tickets/" + saved.getId());
        return ResponseEntity.created(location).body(ticketRestMapper.toDto(saved));
    }

    @PutMapping("/{id}")
    public ResponseEntity<TicketResponseDto> updateTicket(@PathVariable Long id,
            @RequestBody TicketRequestDto request) {

        Ticket ticket = new Ticket();
        ticket.setId(id);
        ticket.setTitulo(request.titulo());
        ticket.setDescripcion(request.descripcion());
        ticket.setUrgencia(request.urgencia());

        Ticket updatedTicket = ticketService.actualizarTicket(ticket);
        TicketResponseDto response = ticketRestMapper.toDto(updatedTicket);
        return ResponseEntity.ok().body(response);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTask(@PathVariable Long id, @RequestBody String user) {
        ticketService.deleteTicket(id, user);
        return ResponseEntity.noContent().build();
    }
}