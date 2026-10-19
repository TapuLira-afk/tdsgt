package com.decisiones.service.infrastructure.repository;

import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.decisiones.service.domain.model.Decision;

public interface DecisionRepository extends MongoRepository<Decision, String> {
    Optional<Decision> findByTicketId(Long ticketId);
}