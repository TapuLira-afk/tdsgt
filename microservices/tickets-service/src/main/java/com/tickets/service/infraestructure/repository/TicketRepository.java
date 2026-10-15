package com.tickets.service.infraestructure.repository;

import com.tickets.service.model.Ticket;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface TicketRepository extends JpaRepository<Ticket, Long> {

    Optional<Ticket> findByCodigo(String codigo);

    List<Ticket> findByEstado(String estado);

    List<Ticket> findByCategoria(String categoria);

    List<Ticket> findByUrgencia(Integer urgencia);

    List<Ticket> findByEstadoAndFechaCreacionBetween(String estado, Instant start, Instant end);

    @Query("SELECT t FROM Ticket t WHERE t.estado = :estado AND t.fechaCreacion BETWEEN :start AND :end")
    List<Ticket> findTicketsByEstadoAndDateRange(@Param("estado") String estado,
            @Param("start") Instant start,
            @Param("end") Instant end);

    @Query("SELECT t FROM Ticket t WHERE t.decisionId = :decisionId")
    Optional<Ticket> findByDecisionId(@Param("decisionId") String decisionId);

    @Query("SELECT t FROM Ticket t WHERE t.estado IN (:estados)")
    List<Ticket> findByEstados(@Param("estados") List<String> estados);
}