package com.decisiones.service.application.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import com.decisiones.service.application.usecases.FeedbackExportService;
import com.decisiones.service.domain.model.DecisionFeedback;
import com.decisiones.service.infrastructure.repository.DecisionFeedbackRepository;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

@Slf4j
@Service
@RequiredArgsConstructor
public class FeedbackExportServiceImpl implements FeedbackExportService {

    private final DecisionFeedbackRepository feedbackRepository;

    @Override
    public Flux<String> exportarParaLayaTrain() {
        Flux<String> cabecera = Flux.just("contexto,categoria_correcta,urgencia_correcta");
        Flux<String> datos = feedbackRepository.findForTraining()
                .map(this::formatearLineaCsv);
        return cabecera.concatWith(datos);
    }

    @Override
    public Mono<Void> exportarAGuardarEnDisco(Path destino) {
        return exportarParaLayaTrain()
                .collectList() // Juntamos todas las líneas en una lista
                .flatMap(lineas -> Mono.fromCallable(() -> {
                    // Esto se ejecuta en un hilo aparte para no bloquear WebFlux
                    try {
                        // Sobrescribimos el archivo cada vez
                        Files.write(destino, lineas, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
                        log.info("Archivo CSV de reentrenamiento actualizado: {}", destino.toAbsolutePath());
                        return true;
                    } catch (IOException e) {
                        log.error("Error al guardar el CSV en disco: {}", e.getMessage(), e);
                        throw e;
                    }
                }).subscribeOn(Schedulers.boundedElastic()).then());
    }

    private String formatearLineaCsv(DecisionFeedback fb) {
        String contexto = escaparCsv(fb.getContexto());
        String categoria = fb.getCategoriaCorrecta() != null ? fb.getCategoriaCorrecta().name() : "";
        String urgencia = fb.getUrgenciaCorrecta() != null ? String.valueOf(fb.getUrgenciaCorrecta()) : "";
        return String.format("%s,%s,%s", contexto, categoria, urgencia);
    }

    private String escaparCsv(String texto) {
        if (texto == null)
            return "\"\"";
        return "\"" + texto.replace("\"", "\"\"") + "\"";
    }
}