package com.tickets.service.infraestructure.adapters.mapper;

import java.util.List;

import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

import com.tickets.service.infraestructure.adapters.dto.in.HistorialResponseDto;
import com.tickets.service.model.TicketHistorial;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface HistorialMapper {

    HistorialResponseDto toResponse(TicketHistorial historial);

    List<HistorialResponseDto> toResponseList(List<TicketHistorial> historiales);
}