package com.tickets.service.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.Instant;

import com.tickets.service.application.usecases.TicketCodeFactory;

@Entity
@Table(name = "tickets")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Ticket {
    private TicketCodeFactory codeFactory;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "codigo", nullable = false, length = 20)
    private String codigo;

    @Column(name = "titulo", nullable = false, length = 200)
    private String titulo;

    @Column(name = "descripcion", nullable = false, columnDefinition = "TEXT")
    private String descripcion;

    @Column(name = "categoria", length = 50)
    private String categoria;

    @Column(name = "urgencia", columnDefinition = "SMALLINT")
    private Integer urgencia;

    @Column(name = "probabilidad", precision = 5, scale = 4)
    private BigDecimal probabilidad;

    @Column(name = "estado", nullable = false, length = 20)
    private String estado;

    @Column(name = "decision_id", length = 36)
    private String decisionId;

    @Column(name = "fecha_creacion", nullable = false)
    private Instant fechaCreacion;

    @Column(name = "fecha_actualizacion", nullable = false)
    private Instant fechaActualizacion;

    @Column(name = "fecha_procesado")
    private Instant fechaProcesado;

    @Version
    @Column(name = "version", nullable = false, columnDefinition = "BIGINT DEFAULT 0")
    private Long version;

    // Constructor específico para inicializar valores por defecto
    public Ticket(String titulo, String descripcion) {
        this.codigo = codeFactory.generarCodigo();
        this.titulo = titulo;
        this.descripcion = descripcion;
        this.estado = "PENDIENTE";
        this.fechaCreacion = Instant.now();
        this.fechaActualizacion = Instant.now();
    }
}