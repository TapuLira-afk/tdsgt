package com.tickets.service.infraestructure.adapters.dto.in;

import java.time.Instant;
import java.util.Map;

public record ApiRestError(
        Instant timestamp,
        int status,
        String message,
        String path,
        Map<String, String> details) {
}