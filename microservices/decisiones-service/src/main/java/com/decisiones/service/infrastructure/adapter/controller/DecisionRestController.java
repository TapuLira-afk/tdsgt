package com.decisiones.service.infrastructure.adapter.controller;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.decisiones.service.application.usecases.DecisionService;
import com.decisiones.service.application.usecases.LayaDecisionService;
import com.decisiones.service.domain.valueobject.CategoriaTicket;
import com.decisiones.service.graphql.codegen.DecisionTO;
import com.decisiones.service.infrastructure.adapter.dto.in.AnalizarRequest;
import com.decisiones.service.infrastructure.adapter.mapper.DecisionMapper;
import com.decisiones.service.infrastructure.repository.DecisionRepository;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * API REST de apoyo (frontend y documentación OpenAPI).
 *
 * <p>
 * La API principal del servicio es GraphQL; este controlador expone las
 * mismas operaciones de forma sencilla para pruebas manuales.
 * </p>
 */
@Slf4j
@RestController
@RequestMapping("/api/decisions")
@RequiredArgsConstructor
public class DecisionRestController {

        private final DecisionRepository decisionRepository;
        private final DecisionMapper decisionMapper;
        private final LayaDecisionService laya;
        private final DecisionService decisionService;

        @GetMapping
        public Flux<DecisionTO> listar(@RequestParam(defaultValue = "50") int limit) {
                int maximo = Math.max(1, Math.min(limit, 200));
                return decisionRepository.findAllByOrderByFechaDecisionDesc(PageRequest.of(0, maximo))
                                .map(decisionMapper::toGraphQl);
        }

        @GetMapping("/{eventId}")
        public Mono<ResponseEntity<DecisionTO>> obtener(@PathVariable String eventId) {
                return Mono.fromCallable(() -> UUID.fromString(eventId))
                                .onErrorMap(e -> new IllegalArgumentException(
                                                "eventId no es un UUID válido: " + eventId))
                                .flatMap(decisionRepository::findById)
                                .map(decisionMapper::toGraphQl)
                                .map(ResponseEntity::ok)
                                .defaultIfEmpty(ResponseEntity.notFound().build());
        }

        @PostMapping("/analizar")
        public Mono<DecisionTO> analizar(@Valid @RequestBody AnalizarRequest request) {
                return laya.decidir(request.ticketId(), request.texto())
                                .map(documento -> {
                                        documento.setEventId(UUID.randomUUID());
                                        documento.setEventType(
                                                        com.trazabilidad.common.enums.EventType.TICKET_CLASIFICADO);
                                        documento.setOccurredAt(java.time.Instant.now().toString());
                                        documento.setCodigo("MANUAL-" + request.ticketId());
                                        return documento;
                                })
                                .flatMap(decisionService::registrarDecision)
                                .map(decisionMapper::toGraphQl);
        }

        @DeleteMapping("/{eventId}")
        public Mono<ResponseEntity<Void>> eliminar(@PathVariable String eventId) {
                return Mono.fromCallable(() -> UUID.fromString(eventId))
                                .onErrorMap(e -> new IllegalArgumentException(
                                                "eventId no es un UUID válido: " + eventId))
                                .flatMap(id -> decisionRepository.existsById(id)
                                                .flatMap(existe -> existe
                                                                ? decisionRepository.deleteById(id)
                                                                                .thenReturn(ResponseEntity.noContent()
                                                                                                .<Void>build())
                                                                : Mono.just(ResponseEntity.notFound().build())));
        }

        @GetMapping("/stats")
        public Mono<Map<String, Object>> estadisticas() {
                Map<String, Long> porCategoria = new LinkedHashMap<>();
                return Flux.fromArray(CategoriaTicket.values())
                                .concatMap(categoria -> decisionRepository.countByCategoria(categoria)
                                                .doOnNext(total -> porCategoria.put(categoria.name(), total)))
                                .then(Mono.fromSupplier(() -> Map.<String, Object>of(
                                                "porCategoria", porCategoria,
                                                "total", porCategoria.values().stream()
                                                                .mapToLong(v -> v == null ? 0L : v).sum())));
        }
}
