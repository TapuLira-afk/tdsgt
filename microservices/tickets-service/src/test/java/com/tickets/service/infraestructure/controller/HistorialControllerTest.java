package com.tickets.service.infraestructure.controller;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.tickets.service.application.usecases.HistorialService;
import com.tickets.service.infraestructure.adapters.dto.in.HistorialResponseDto;

@WebMvcTest(HistorialController.class)
class HistorialControllerTest {

        @Autowired
        private MockMvc mockMvc;

        @MockitoBean
        private HistorialService historialService;

        @Test
        void obtenerHistorial_devuelveListaY200() throws Exception {
                HistorialResponseDto dto = mock(HistorialResponseDto.class);
                when(historialService.obtenerHistorial(1L)).thenReturn(List.of(dto));

                mockMvc.perform(get("/api/tickets/{ticketId}/historial", 1L))
                                .andExpect(status().isOk())
                                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                                .andExpect(jsonPath("$.length()").value(1));

                verify(historialService).obtenerHistorial(1L);
        }

        @Test
        void obtenerHistorial_listaVaciaDevuelve200YArrayVacio() throws Exception {
                when(historialService.obtenerHistorial(99L)).thenReturn(List.of());

                mockMvc.perform(get("/api/tickets/{ticketId}/historial", 99L))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$").isArray())
                                .andExpect(jsonPath("$.length()").value(0));
        }

        @Test
        void obtenerUltimoCambio_devuelve200() throws Exception {
                HistorialResponseDto dto = mock(HistorialResponseDto.class);
                when(historialService.obtenerUltimoCambio(5L)).thenReturn(dto);

                mockMvc.perform(get("/api/tickets/{ticketId}/historial/ultimo", 5L))
                                .andExpect(status().isOk())
                                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));

                verify(historialService).obtenerUltimoCambio(5L);
        }
}