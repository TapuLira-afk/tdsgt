package com.tickets.infraestructure.mapper;

import com.tickets.service.model.Ticket;
import com.tickets.service.application.dto.*;
import org.mapstruct.*;
import org.springframework.stereotype.Component;

@Component
@Mapper(componentModel = "spring", 
        nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE,
        nullValueCheckStrategy = NullValueCheckStrategy.ALWAYS)
public interface TicketRestMapper {
    
    /**
     * Convierte un Ticket a TicketDTO
     * @param ticket El ticket a convertir
     * @return El TicketDTO resultante
     */
    @Mapping(target = "fechaCreacion", expression = "java(toLocalDateTime(ticket.getFechaCreacion()))")
    @Mapping(target = "fechaActualizacion", expression = "java(toLocalDateTime(ticket.getFechaActualizacion()))")
    @Mapping(target = "fechaProcesado", expression = "java(toLocalDateTime(ticket.getFechaProcesado()))")
    TicketDTO toDTO(Ticket ticket);
    
    /**
     * Convierte un TicketDTO a Ticket
     * @param ticketDTO El TicketDTO a convertir
     * @return El Ticket resultante
     */
    @Mapping(target = "fechaCreacion", expression = "java(toInstant(ticketDTO.getFechaCreacion()))")
    @Mapping(target = "fechaActualizacion", expression = "java(toInstant(ticketDTO.getFechaActualizacion()))")
    @Mapping(target = "fechaProcesado", expression = "java(toInstant(ticketDTO.getFechaProcesado()))")
    Ticket toEntity(TicketDTO ticketDTO);
    
    /**
     * Convierte CreateTicketRequest a Ticket
     * @param request El request de creación
     * @return El Ticket resultante
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "fechaCreacion", expression = "java(java.time.Instant.now())")
    @Mapping(target = "fechaActualizacion", expression = "java(java.time.Instant.now())")
    @Mapping(target = "version", expression = "java(0L)")
    Ticket toEntity(CreateTicketRequest request);
    
    /**
     * Convierte UpdateTicketRequest a Ticket
     * @param request El request de actualización
     * @param existingTicket El ticket existente
     * @return El Ticket actualizado
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "fechaCreacion", ignore = true)
    @Mapping(target = "fechaActualizacion", expression = "java(java.time.Instant.now())")
    @Mapping(target = "version", ignore = true)
    void updateEntityFromRequest(UpdateTicketRequest request, @MappingTarget Ticket existingTicket);
    
    /**
     * Convierte Ticket a CreateTicketRequest (para uso en respuestas de creación)
     * @param ticket El ticket a convertir
     * @return El CreateTicketRequest resultante
     */
    @Mapping(target = "fechaCreacion", ignore = true)
    @Mapping(target = "fechaActualizacion", ignore = true)
    @Mapping(target = "fechaProcesado", ignore = true)
    @Mapping(target = "version", ignore = true)
    CreateTicketRequest toCreateRequest(Ticket ticket);
    
    /**
     * Convierte Ticket a UpdateTicketRequest (para uso en respuestas de actualización)
     * @param ticket El ticket a convertir
     * @return El UpdateTicketRequest resultante
     */
    @Mapping(target = "fechaCreacion", ignore = true)
    @Mapping(target = "fechaActualizacion", ignore = true)
    @Mapping(target = "version", ignore = true)
    UpdateTicketRequest toUpdateRequest(Ticket ticket);
    
    /**
     * Convierte Instant a LocalDateTime
     * @param instant El Instant a convertir
     * @return El LocalDateTime resultante
     */
    default LocalDateTime toLocalDateTime(Instant instant) {
        if (instant == null) {
            return null;
        }
        return instant.atZone(ZoneId.systemDefault()).toLocalDateTime();
    }
    
    /**
     * Convierte LocalDateTime a Instant
     * @param localDateTime El LocalDateTime a convertir
     * @return El Instant resultante
     */
    default Instant toInstant(LocalDateTime localDateTime) {
        if (localDateTime == null) {
            return null;
        }
        return localDateTime.atZone(ZoneId.systemDefault()).toInstant();
    }
}