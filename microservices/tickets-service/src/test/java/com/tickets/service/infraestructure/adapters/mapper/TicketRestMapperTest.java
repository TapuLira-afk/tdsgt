package com.tickets.service.infraestructure.adapters.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Instant;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import com.tickets.service.infraestructure.adapters.dto.in.TicketResponseDto;
import com.tickets.service.infraestructure.adapters.dto.on.TicketRequestDto;
import com.tickets.service.model.Ticket;
import com.trazabilidad.common.enums.EstadoTicket;

class TicketRestMapperTest {

    private final TicketRestMapper mapper = Mappers.getMapper(TicketRestMapper.class);

    @Test
    @DisplayName("toDto copia todos los campos del ticket")
    void toDto() {
        Instant ahora = Instant.now();
        Ticket ticket = Ticket.builder()
                .id(1L)
                .codigo("TCK-2026-000001")
                .titulo("t")
                .descripcion("d")
                .categoria("SOPORTE")
                .urgencia(3)
                .probabilidad(new BigDecimal("0.75"))
                .estado(EstadoTicket.PROCESADO)
                .decisionId("dec-1")
                .fechaCreacion(ahora)
                .fechaActualizacion(ahora)
                .version(4L)
                .build();

        TicketResponseDto dto = mapper.toDto(ticket);

        assertThat(dto.id()).isEqualTo(1L);
        assertThat(dto.codigo()).isEqualTo("TCK-2026-000001");
        assertThat(dto.categoria()).isEqualTo("SOPORTE");
        assertThat(dto.estado()).isEqualTo(EstadoTicket.PROCESADO);
        assertThat(dto.version()).isEqualTo(4L);
    }

    @Test
    @DisplayName("toDtoTicket solo mapea los campos de entrada")
    void toDtoTicket() {
        Ticket ticket = mapper.toDtoTicket(new TicketRequestDto("t", "d", 2));

        assertThat(ticket.getTitulo()).isEqualTo("t");
        assertThat(ticket.getDescripcion()).isEqualTo("d");
        assertThat(ticket.getUrgencia()).isEqualTo(2);
        assertThat(ticket.getId()).isNull();
        assertThat(ticket.getCodigo()).isNull();
        assertThat(ticket.getEstado()).isEqualTo(EstadoTicket.PENDIENTE);
    }
}
