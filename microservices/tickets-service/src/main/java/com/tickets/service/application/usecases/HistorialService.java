package com.tickets.service.application.usecases;

import java.util.List;

import com.tickets.service.infraestructure.adapters.dto.in.HistorialResponseDto;
import com.tickets.service.model.valueObject.EstadoTicket;

public interface HistorialService {

    List<HistorialResponseDto> obtenerHistorial(Long ticketId);

    HistorialResponseDto obtenerUltimoCambio(Long ticketId);

    void registrarCreacion(Long ticketId);

    void registrarClasificacion(Long ticketId, String categoriaAnterior, Integer urgenciaAnterior);

    void registrarCambioManual(Long ticketId, Long operadorId);

    void registrarEliminacion(Long ticketId, EstadoTicket estadoAnterior);
}