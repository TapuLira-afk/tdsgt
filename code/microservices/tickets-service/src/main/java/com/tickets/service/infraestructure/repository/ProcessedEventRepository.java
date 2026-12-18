package com.tickets.service.infraestructure.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.tickets.service.model.ProcessedEvent;

import java.util.UUID;

public interface ProcessedEventRepository extends JpaRepository<ProcessedEvent, Long> {
    boolean existsByEventIdAndConsumerGroup(UUID eventId, String consumerGroup);
}