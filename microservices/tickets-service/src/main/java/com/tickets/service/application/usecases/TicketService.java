package com.tickets.service.application.usecases;

import com.tickets.service.model.Ticket;
import java.util.List;
import java.util.Optional;

public interface TicketService {
    
    /**
     * Crea un nuevo ticket en el sistema
     * @param ticket El ticket a crear
     * @return El ticket creado con su ID asignado
     */
    Ticket crearTicket(Ticket ticket);
    
    /**
     * Obtiene un ticket por su ID
     * @param id El ID del ticket
     * @return Optional con el ticket encontrado o vacío si no existe
     */
    Optional<Ticket> obtenerTicket(Long id);
    
    /**
     * Actualiza un ticket existente
     * @param ticket El ticket actualizado
     * @return El ticket actualizado
     */
    Ticket actualizarTicket(Ticket ticket);
    
    /**
     * Obtiene todos los tickets del sistema
     * @return Lista de todos los tickets
     */
    List<Ticket> obtenerTodosTickets();
    
    /**
     * Obtiene tickets por estado
     * @param estado El estado a buscar
     * @return Lista de tickets con el estado especificado
     */
    List<Ticket> obtenerTicketsPorEstado(String estado);
    
    /**
     * Obtiene un ticket por código
     * @param codigo El código del ticket
     * @return Optional con el ticket encontrado o vacío si no existe
     */
    Optional<Ticket> obtenerTicketPorCodigo(String codigo);
}