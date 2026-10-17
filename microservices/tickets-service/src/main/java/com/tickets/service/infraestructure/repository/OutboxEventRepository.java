package com.tickets.service.infraestructure.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.tickets.service.model.OutboxEvent;
import com.tickets.service.model.valueObject.OutboxStatus;

import java.util.List;
import java.util.UUID;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, UUID> {

        /**
         * Devuelve los eventos pendientes ordenados por antigüedad.
         * Bloquea las filas (FOR UPDATE SKIP LOCKED) para que varias
         * instancias del publisher no procesen el mismo evento.
         */
        @Query(value = """
                        SELECT * FROM outbox_event
                        WHERE status = 'PENDIENTE'
                        ORDER BY created_at ASC
                        LIMIT :limit
                        FOR UPDATE SKIP LOCKED
                        """, nativeQuery = true)
        List<OutboxEvent> lockPendientes(@Param("limit") int limit);

        /**
         * Consulta simple sin locking, útil para métricas o inspección manual.
         */
        List<OutboxEvent> findByStatusOrderByCreatedAtAsc(OutboxStatus status);

        /**
         * Cuenta cuántos eventos hay en un estado concreto (para métricas).
         */
        long countByStatus(OutboxStatus status);

        /**
         * Borra los eventos publicados hace más de X tiempo (purga programada).
         */
        @Query(value = """
                        DELETE FROM outbox_event
                        WHERE status = 'PUBLICADO'
                          AND published_at < :threshold
                        """, nativeQuery = true)
        int purgarPublicadosAntesDe(@Param("threshold") java.time.Instant threshold);
}