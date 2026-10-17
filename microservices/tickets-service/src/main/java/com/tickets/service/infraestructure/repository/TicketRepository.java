package com.tickets.service.infraestructure.repository;

import com.tickets.service.model.Ticket;
import com.tickets.service.model.valueObject.EstadoTicket;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface TicketRepository extends JpaRepository<Ticket, Long> {

    // ============================================================
    // Consultas de tickets ACTIVOS (deletedAt IS NULL)
    // ============================================================

    @Query("SELECT t FROM Ticket t WHERE t.id = :id AND t.deletedAt IS NULL")
    Optional<Ticket> findActivoById(@Param("id") Long id);

    @Query("SELECT t FROM Ticket t WHERE t.codigo = :codigo AND t.deletedAt IS NULL")
    Optional<Ticket> findActivoByCodigo(@Param("codigo") String codigo);

    @Query("SELECT t FROM Ticket t WHERE t.deletedAt IS NULL")
    List<Ticket> findAllActivos();

    @Query("SELECT t FROM Ticket t WHERE t.deletedAt IS NULL AND t.estado = :estado")
    List<Ticket> findActivosByEstado(@Param("estado") EstadoTicket estado);

    @Query("SELECT t FROM Ticket t WHERE t.deletedAt IS NULL AND t.categoria = :categoria")
    List<Ticket> findActivosByCategoria(@Param("categoria") String categoria);

    @Query("SELECT t FROM Ticket t WHERE t.deletedAt IS NULL AND t.urgencia = :urgencia")
    List<Ticket> findActivosByUrgencia(@Param("urgencia") Integer urgencia);

    @Query("SELECT t FROM Ticket t WHERE t.deletedAt IS NULL "
            + "AND t.estado = :estado AND t.fechaCreacion BETWEEN :start AND :end")
    List<Ticket> findActivosByEstadoAndFechaCreacionBetween(
            @Param("estado") EstadoTicket estado,
            @Param("start") Instant start,
            @Param("end") Instant end);

    @Query("SELECT t FROM Ticket t WHERE t.deletedAt IS NULL AND t.decisionId = :decisionId")
    Optional<Ticket> findActivoByDecisionId(@Param("decisionId") String decisionId);

    @Query("SELECT t FROM Ticket t WHERE t.deletedAt IS NULL AND t.estado IN :estados")
    List<Ticket> findActivosByEstados(@Param("estados") List<EstadoTicket> estados);

    // ============================================================
    // Consultas de TODOS los tickets (incluye eliminados)
    // Solo para auditoría / admin / comprobación de unicidad
    // ============================================================

    @Query("SELECT t FROM Ticket t WHERE t.id = :id")
    Optional<Ticket> findByIdIncludingDeleted(@Param("id") Long id);

    @Query("SELECT t FROM Ticket t WHERE t.codigo = :codigo")
    Optional<Ticket> findByCodigoIncludingDeleted(@Param("codigo") String codigo);

    // ===========================================================
    // Unicidad (NO filtra eliminados: la constraint UNIQUE es global)
    // ============================================================

    boolean existsByCodigo(String codigo);
}