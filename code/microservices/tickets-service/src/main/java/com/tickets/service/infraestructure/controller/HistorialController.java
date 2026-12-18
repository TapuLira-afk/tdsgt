package com.tickets.service.infraestructure.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.tickets.service.application.usecases.HistorialService;
import com.tickets.service.infraestructure.adapters.dto.in.HistorialResponseDto;

import java.util.List;

@RestController
@RequestMapping("/api/tickets/{ticketId}/historial")
@RequiredArgsConstructor
public class HistorialController {

    private final HistorialService historialService;

    /**
     * Devuelve el historial completo del ticket ordenado cronológicamente
     * ascendente.
     * Útil para mostrar una timeline en la UI.
     */
    @GetMapping
    public ResponseEntity<List<HistorialResponseDto>> obtenerHistorial(
            @PathVariable Long ticketId) {

        return ResponseEntity.ok(historialService.obtenerHistorial(ticketId));
    }

    /**
     * Devuelve el último cambio registrado en el ticket.
     * Útil para mostrar "última modificación".
     */
    @GetMapping("/ultimo")
    public ResponseEntity<HistorialResponseDto> obtenerUltimoCambio(
            @PathVariable Long ticketId) {

        return ResponseEntity.ok(historialService.obtenerUltimoCambio(ticketId));
    }
}
