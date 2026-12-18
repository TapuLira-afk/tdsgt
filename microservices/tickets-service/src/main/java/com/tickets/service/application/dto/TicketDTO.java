package com.tickets.service.application.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TicketDTO {
    private Long id;
    private String codigo;
    private String titulo;
    private String descripcion;
    private String categoria;
    private Integer urgencia;
    private BigDecimal probabilidad;
    private String estado;
    private String decisionId;
    private LocalDateTime fechaCreacion;
    private LocalDateTime fechaActualizacion;
    private LocalDateTime fechaProcesado;
    private Long version;
}