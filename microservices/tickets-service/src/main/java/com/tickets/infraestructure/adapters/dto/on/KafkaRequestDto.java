package com.tickets.infraestructure.adapters.dto.on;

public record KafkaRequestDto(
    String id,
    String message
) {}
