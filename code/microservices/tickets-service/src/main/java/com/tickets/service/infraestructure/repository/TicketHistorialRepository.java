package com.tickets.service.infraestructure.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.tickets.service.model.TicketHistorial;

import java.util.List;
import java.util.Optional;

public interface TicketHistorialRepository extends JpaRepository<TicketHistorial, Long> {

    List<TicketHistorial> findByTicketIdOrderByFechaCambioAsc(Long ticketId);

    Page<TicketHistorial> findByTicketIdOrderByFechaCambioDesc(Long ticketId, Pageable pageable);

    Optional<TicketHistorial> findFirstByTicketIdOrderByFechaCambioDesc(Long ticketId);
}