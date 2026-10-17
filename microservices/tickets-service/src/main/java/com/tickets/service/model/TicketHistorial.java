package com.tickets.service.model;

import java.time.Instant;

import com.tickets.service.model.valueObject.EstadoTicket;
import com.tickets.service.model.valueObject.OrigenCambio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "ticket_historial")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TicketHistorial {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "ticket_id", nullable = false)
    private Long ticketId;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_anterior", length = 20)
    private EstadoTicket estadoAnterior;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_nuevo", nullable = false, length = 20)
    private EstadoTicket estadoNuevo;

    @Column(name = "categoria_anterior", length = 50)
    private String categoriaAnterior;

    @Column(name = "categoria_nueva", length = 50)
    private String categoriaNueva;

    @Column(name = "urgencia_anterior")
    private Integer urgenciaAnterior;

    @Column(name = "urgencia_nueva")
    private Integer urgenciaNueva;

    @Enumerated(EnumType.STRING)
    @Column(name = "origen", nullable = false, length = 30)
    private OrigenCambio origen;

    @Column(name = "fecha_cambio", nullable = false)
    private Instant fechaCambio;

    // ---------- Lifecycle ----------

    @PrePersist
    void onCreate() {
        if (fechaCambio == null)
            fechaCambio = Instant.now();
    }
}