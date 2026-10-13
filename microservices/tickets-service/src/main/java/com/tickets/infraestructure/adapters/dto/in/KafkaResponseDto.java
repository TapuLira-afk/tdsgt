package com.tickets.infraestructure.adapters.dto.in;

public record KafkaResponseDto(
    Long id,
    String status,
    String channel
) {}
