package com.tickets.service.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

import com.tickets.service.model.valueObject.EstadoTicket;

@Entity
@Table(name = "tickets")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "codigo", nullable = false, length = 20, unique = true)
    private String codigo;

    @Column(name = "titulo", nullable = false, length = 200)
    private String titulo;

    @Column(name = "descripcion", nullable = false, columnDefinition = "TEXT")
    private String descripcion;

    @Column(name = "categoria", length = 50)
    private String categoria;

    @Column(name = "urgencia")
    private Integer urgencia;

    @Column(name = "probabilidad", precision = 5, scale = 4)
    private BigDecimal probabilidad;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    private EstadoTicket estado = EstadoTicket.PENDIENTE;

    @Column(name = "decision_id", length = 36)
    private String decisionId;

    @Column(name = "fecha_creacion", nullable = false)
    private Instant fechaCreacion;

    @Column(name = "fecha_actualizacion", nullable = false)
    private Instant fechaActualizacion;

    @Column(name = "fecha_procesado")
    private Instant fechaProcesado;

    // ---------- Soft delete ----------

    @Column(name = "deleted_at")
    private Instant deletedAt;

    @Column(name = "deleted_by", length = 100)
    private String deletedBy;

    @Builder.Default
    @Version
    @Column(name = "version", nullable = false)
    private Long version = 0L;

    // ---------- Lifecycle ----------

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        if (fechaCreacion == null)
            fechaCreacion = now;
        if (fechaActualizacion == null)
            fechaActualizacion = now;
        if (estado == null)
            estado = EstadoTicket.PENDIENTE;
        if (version == null)
            version = 0L;
    }

    @PreUpdate
    void onUpdate() {
        fechaActualizacion = Instant.now();
    }

    // ---------- Lógica de dominio ----------

    public void clasificar(String categoria, Integer urgencia,
            BigDecimal probabilidad, String decisionId) {
        this.categoria = categoria;
        this.urgencia = urgencia;
        this.probabilidad = probabilidad;
        this.decisionId = decisionId;
    }

    public void marcarProcesado() {
        this.estado = EstadoTicket.PROCESADO;
        this.fechaProcesado = Instant.now();
    }

    public void marcarError() {
        this.estado = EstadoTicket.ERROR;
    }

    public void eliminar(String usuario) {
        if (this.deletedAt != null) {
            return; // idempotente
        }
        this.deletedAt = Instant.now();
        this.deletedBy = usuario;
        this.estado = EstadoTicket.ELIMINADO;
    }

    public boolean isEliminado() {
        return this.deletedAt != null;
    }
}