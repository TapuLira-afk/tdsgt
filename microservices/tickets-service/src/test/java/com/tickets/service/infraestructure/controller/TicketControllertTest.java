package com.tickets.service.infraestructure.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.tickets.service.application.usecases.TicketService;
import com.tickets.service.infraestructure.adapters.dto.in.TicketResponseDto;
import com.tickets.service.infraestructure.adapters.mapper.TicketRestMapper;
import com.tickets.service.model.Ticket;

@WebMvcTest(TicketController.class)
class TicketControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TicketService ticketService;

    @MockitoBean
    private TicketRestMapper ticketRestMapper;

    // ---------- GET /api/tickets ----------

    @Test
    void getTickets_devuelveListaY200() throws Exception {
        Ticket t1 = mock(Ticket.class);
        Ticket t2 = mock(Ticket.class);
        TicketResponseDto d1 = mock(TicketResponseDto.class);
        TicketResponseDto d2 = mock(TicketResponseDto.class);

        when(ticketService.obtenerTodosTickets()).thenReturn(List.of(t1, t2));
        when(ticketRestMapper.toDtoList(List.of(t1, t2))).thenReturn(List.of(d1, d2));

        mockMvc.perform(get("/api/tickets"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void getTickets_listaVaciaDevuelve200YArrayVacio() throws Exception {
        when(ticketService.obtenerTodosTickets()).thenReturn(List.of());
        when(ticketRestMapper.toDtoList(List.of())).thenReturn(List.of());

        mockMvc.perform(get("/api/tickets"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    // ---------- GET /api/tickets/{id} ----------

    @Test
    void getTicket_existente_devuelve200() throws Exception {
        Ticket ticket = mock(Ticket.class);
        TicketResponseDto dto = mock(TicketResponseDto.class);

        when(ticketService.obtenerTicket(7L)).thenReturn(Optional.of(ticket));
        when(ticketRestMapper.toDto(ticket)).thenReturn(dto);

        mockMvc.perform(get("/api/tickets/{id}", 7L))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));

        verify(ticketRestMapper).toDto(ticket);
    }

    @Test
    void getTicket_inexistente_devuelve404() throws Exception {
        when(ticketService.obtenerTicket(404L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/tickets/{id}", 404L))
                .andExpect(status().isNotFound());

        verifyNoInteractions(ticketRestMapper);
    }

    // ---------- POST /api/tickets ----------

    @Test
    void createTicket_valido_devuelve201ConLocation() throws Exception {
        Ticket mapped = mock(Ticket.class);
        Ticket saved = mock(Ticket.class);
        TicketResponseDto dto = mock(TicketResponseDto.class);

        when(ticketRestMapper.toDtoTicket(any())).thenReturn(mapped);
        when(ticketService.crearTicket(mapped)).thenReturn(saved);
        when(saved.getId()).thenReturn(42L);
        when(ticketRestMapper.toDto(saved)).thenReturn(dto);

        mockMvc.perform(post("/api/tickets")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"titulo\":\"T\",\"descripcion\":\"D\",\"categoria\":\"CAT\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/tickets/42"));

        verify(ticketService).crearTicket(mapped);
    }

    // ---------- PUT /api/tickets/{id} ----------

    @Test
    void updateTicket_devuelve200YAsignaIdDelPath() throws Exception {
        Ticket incoming = mock(Ticket.class);
        Ticket updated = mock(Ticket.class);
        TicketResponseDto dto = mock(TicketResponseDto.class);

        when(ticketRestMapper.toDtoTicket(any())).thenReturn(incoming);
        when(ticketService.actualizarTicket(incoming)).thenReturn(updated);
        when(ticketRestMapper.toDto(updated)).thenReturn(dto);

        mockMvc.perform(put("/api/tickets/{id}", 9L)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"titulo\":\"T\",\"descripcion\":\"D\"}"))
                .andExpect(status().isOk());

        verify(incoming).setId(9L);
        verify(ticketService).actualizarTicket(incoming);
    }

    // ---------- DELETE /api/tickets/{id} ----------

    @Test
    void deleteTicket_sinParametroUsaDefaultSistema() throws Exception {
        mockMvc.perform(delete("/api/tickets/{id}", 3L))
                .andExpect(status().isNoContent());

        verify(ticketService).deleteTicket(3L, "sistema");
    }

    @Test
    void deleteTicket_conUsuarioPropagaElValor() throws Exception {
        mockMvc.perform(delete("/api/tickets/{id}", 3L)
                .param("usuario", "jdoe"))
                .andExpect(status().isNoContent());

        verify(ticketService).deleteTicket(3L, "jdoe");
    }
}