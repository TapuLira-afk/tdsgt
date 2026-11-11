package com.decisiones.service.application.usecases;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import java.nio.file.Path;

public interface FeedbackExportService {
    // El que ya teníamos para Swagger
    Flux<String> exportarParaLayaTrain();

    // El nuevo para guardar automáticamente
    Mono<Void> exportarAGuardarEnDisco(Path destino);
}