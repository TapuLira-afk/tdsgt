package com.decisiones.service.application.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import com.decisiones.service.application.usecases.FeedbackExportService;
import com.decisiones.service.application.usecases.LayaRetrainService;

import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.file.Path;

@Slf4j
@Service
@RequiredArgsConstructor
public class LayaRetrainServiceImpl implements LayaRetrainService {

    private final FeedbackExportService feedbackExportService;

    private static final Path CSV_PATH = Path.of("/app/data/laya_feedback.csv");
    private static final Path OUTPUT_DIR = Path.of("/app/models/laya_checkpoint");

    /**
     * Se ejecuta en segundo plano. Spring usará un hilo del pool asíncrono.
     */
    @Async
    public void exportarYEntrenar() {
        log.info("Iniciando ciclo de reentrenamiento automático...");

        feedbackExportService.exportarAGuardarEnDisco(CSV_PATH)
                .then(Mono.fromCallable(() -> {
                    ejecutarLayaTrain();
                    return true;
                }).subscribeOn(Schedulers.boundedElastic()).then())
                .subscribe(
                        null,
                        error -> log.error("Error en el reentrenamiento automático", error));
    }

    private void ejecutarLayaTrain() throws Exception {
        // Ajusta el comando según cómo tengas instalado laya-train
        ProcessBuilder pb = new ProcessBuilder(
                "laya-train",
                "--data", CSV_PATH.toString(),
                "--text-column", "contexto",
                "--label-column", "categoria_correcta",
                "--out", OUTPUT_DIR.toString(),
                "--base", "multilingual");

        // Unimos la salida de error con la salida estándar para leerlo todo junto
        pb.redirectErrorStream(true);

        log.info("Lanzando comando: {}", String.join(" ", pb.command()));
        Process process = pb.start();

        // Leer la salida del proceso línea a línea y volcarla al log
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                log.info("[laya-train] {}", line);
            }
        }

        int exitCode = process.waitFor();
        if (exitCode != 0) {
            throw new IllegalStateException("laya-train falló con código de salida " + exitCode);
        }
        log.info("Reentrenamiento completado con éxito. Checkpoint en: {}", OUTPUT_DIR);
    }
}
