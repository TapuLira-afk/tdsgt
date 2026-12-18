package com.tickets.service.infraestructure.adapters.mapper;

import java.util.List;

import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import com.tickets.service.infraestructure.adapters.dto.in.TicketResponseDto;
import com.tickets.service.infraestructure.adapters.dto.on.TicketRequestDto;
import com.tickets.service.model.Ticket;

@Mapper(componentModel = "spring")
public interface TicketRestMapper {
    TicketResponseDto toDto(Ticket ticket);

    List<TicketResponseDto> toDtoList(List<Ticket> tickets);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "titulo", source = "titulo")
    @Mapping(target = "descripcion", source = "descripcion")
    @Mapping(target = "urgencia", source = "urgencia")
    void updateEntityFromDto(TicketRequestDto dto, @MappingTarget Ticket ticket);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "titulo", source = "titulo")
    @Mapping(target = "descripcion", source = "descripcion")
    @Mapping(target = "urgencia", source = "urgencia")
    Ticket toDtoTicket(TicketRequestDto ticket);
}
