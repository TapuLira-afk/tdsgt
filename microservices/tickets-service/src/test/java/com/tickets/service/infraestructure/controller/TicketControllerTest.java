package com.tickets.service.infraestructure.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.tickets.service.application.usecases.TicketService;
import com.tickets.service.infraestructure.adapters.dto.in.TicketResponseDto;
import com.tickets.service.infraestructure.adapters.dto.on.TicketRequestDto;
import com.tickets.service.infraestructure.adapters.mapper.TicketRestMapper;
import com.tickets.service.model.Ticket;
import com.trazabilidad.common.enums.EstadoTicket;

@WebMvcTest(TicketController.class)
class TicketControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TicketService ticketService;

    @MockitoBean
    private TicketRestMapper ticketRestMapper;

    private static TicketResponseDto respuesta(Long id) {
        return new TicketResponseDto(id, "TCK-2026-000001", "t", "d", null, 2, null,
                EstadoTicket.PENDIENTE, null, Instant.now(), Instant.now(), null, 0L);
    }

    @Test
    @DisplayName("POST con título en blanco devuelve 400 y el detalle del campo")
    void crearTicketInvalido() throws Exception {
        mockMvc.perform(post("/api/tickets")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"titulo\":\"  \",\"descripcion\":\"algo\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.details.titulo").exists());
    }

    @Test
    @DisplayName("POST con urgencia fuera de rango devuelve 400")
    void crearTicketUrgenciaInvalida() throws Exception {
        mockMvc.perform(post("/api/tickets")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"titulo\":\"t\",\"descripcion\":\"d\",\"urgencia\":9}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.urgencia").exists());
    }

    @Test
    @DisplayName("POST válido devuelve 201 con Location y el ticket creado")
    void crearTicketValido() throws Exception {
        Ticket saved = Ticket.builder().id(1L).build();
        when(ticketRestMapper.toDtoTicket(any(TicketRequestDto.class)))
                .thenReturn(Ticket.builder().titulo("No puedo entrar").descripcion("Error 500").build());
        when(ticketService.crearTicket(any(Ticket.class))).thenReturn(saved);
        when(ticketRestMapper.toDto(saved)).thenReturn(respuesta(1L));

        mockMvc.perform(post("/api/tickets")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"titulo\":\"No puedo entrar\",\"descripcion\":\"Error 500\",\"urgencia\":2}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/tickets/1"))
                .andExpect(jsonPath("$.codigo").value("TCK-2026-000001"));
    }

    @Test
    @DisplayName("GET de un id inexistente devuelve 404")
    void obtenerTicketNoExiste() throws Exception {
        when(ticketService.obtenerTicket(99L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/tickets/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("PUT delega la actualización en el servicio")
    void actualizarTicket() throws Exception {
        Ticket updated = Ticket.builder().id(2L).build();
        when(ticketRestMapper.toDtoTicket(any(TicketRequestDto.class)))
                .thenReturn(Ticket.builder().titulo("nuevo").descripcion("desc").urgencia(3).build());
        when(ticketService.actualizarTicket(any(Ticket.class))).thenReturn(updated);
        when(ticketRestMapper.toDto(updated)).thenReturn(respuesta(2L));

        mockMvc.perform(put("/api/tickets/2")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"titulo\":\"nuevo\",\"descripcion\":\"desc\",\"urgencia\":3}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(2));
    }

    @Test
    @DisplayName("DELETE usa 'sistema' como usuario por defecto y devuelve 204")
    void eliminarTicket() throws Exception {
        mockMvc.perform(delete("/api/tickets/5"))
                .andExpect(status().isNoContent());

        verify(ticketService).deleteTicket(5L, "sistema");
    }

    @Test
    @DisplayName("DELETE acepta el usuario por query param")
    void eliminarTicketConUsuario() throws Exception {
        mockMvc.perform(delete("/api/tickets/6").param("usuario", "lira"))
                .andExpect(status().isNoContent());

        verify(ticketService).deleteTicket(eq(6L), eq("lira"));
    }
}
