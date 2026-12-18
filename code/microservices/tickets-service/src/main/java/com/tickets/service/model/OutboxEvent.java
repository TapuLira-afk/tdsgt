package com.tickets.service.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.springframework.data.domain.Persistable;

import com.tickets.service.model.valueObject.OutboxStatus;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "outbox_event", indexes = {
        @Index(name = "idx_outbox_status_created", columnList = "status, created_at"),
        @Index(name = "idx_outbox_aggregate", columnList = "aggregate_type, aggregate_id")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OutboxEvent implements Persistable<UUID> {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "aggregate_type", nullable = false, length = 50)
    private String aggregateType;

    @Column(name = "aggregate_id", nullable = false)
    private Long aggregateId;

    @Column(name = "event_type", nullable = false, length = 50)
    private String eventType;

    /**
     * Evento serializado a JSON. Es lo que viajará por Kafka tal cual.
     * En BD es jsonb, en Java lo tratamos como String para no acoplarnos
     * a una clase concreta de payload.
     */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "payload", nullable = false, columnDefinition = "jsonb")
    private String payload;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private OutboxStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    // ---------- Persistable ----------

    /**
     * Siempre es nuevo: la creación del evento es la única operación
     * que hace save(). El publisher modifica el estado de la entidad
     * ya gestionada (dirty checking), no hace save().
     */
    @Override
    public boolean isNew() {
        return true;
    }

    // ---------- Lifecycle ----------

    @PrePersist
    void onCreate() {
        if (id == null)
            id = UUID.randomUUID();
        if (createdAt == null)
            createdAt = Instant.now();
        if (status == null)
            status = OutboxStatus.PENDIENTE;
    }

    // ---------- Lógica de dominio ----------

    public void marcarPublicado() {
        this.status = OutboxStatus.PUBLICADO;
        this.publishedAt = Instant.now();
        this.errorMessage = null;
    }

    public void marcarError(String mensaje) {
        this.status = OutboxStatus.ERROR;
        this.errorMessage = mensaje;
    }

    public void resetearAPendiente() {
        this.status = OutboxStatus.PENDIENTE;
        this.errorMessage = null;
    }

    public boolean esPendiente() {
        return this.status == OutboxStatus.PENDIENTE;
    }

    public boolean esPublicado() {
        return this.status == OutboxStatus.PUBLICADO;
    }

    public boolean esError() {
        return this.status == OutboxStatus.ERROR;
    }
}