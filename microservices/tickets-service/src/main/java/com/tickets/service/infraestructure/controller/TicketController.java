package com.tickets.service.infraestructure.controller;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.tickets.service.application.usecases.TicketService;
import com.tickets.service.infraestructure.adapters.dto.in.TicketResponseDto;
import com.tickets.service.infraestructure.adapters.dto.on.TicketRequestDto;
import com.tickets.service.infraestructure.adapters.mapper.TicketRestMapper;
import com.tickets.service.model.Ticket;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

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
    public ResponseEntity<TicketResponseDto> createTicket(@Valid @RequestBody TicketRequestDto request) {
        Ticket saved = ticketService.crearTicket(ticketRestMapper.toDtoTicket(request));
        URI location = URI.create("/api/tickets/" + saved.getId());
        return ResponseEntity.created(location).body(ticketRestMapper.toDto(saved));
    }

    @PutMapping("/{id}")
    public ResponseEntity<TicketResponseDto> updateTicket(@PathVariable Long id,
            @Valid @RequestBody TicketRequestDto request) {

        Ticket ticket = ticketRestMapper.toDtoTicket(request);
        ticket.setId(id);

        Ticket updated = ticketService.actualizarTicket(ticket);
        return ResponseEntity.ok(ticketRestMapper.toDto(updated));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTicket(@PathVariable Long id,
            @RequestParam(name = "usuario", defaultValue = "sistema") String usuario) {
        ticketService.deleteTicket(id, usuario);
        return ResponseEntity.noContent().build();
    }
}
