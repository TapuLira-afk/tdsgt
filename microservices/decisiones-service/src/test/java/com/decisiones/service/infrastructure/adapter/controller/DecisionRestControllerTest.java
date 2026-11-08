package com.decisiones.service.infrastructure.adapter.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;

import com.decisiones.service.application.usecases.DecisionService;
import com.decisiones.service.application.usecases.LayaDecisionService;
import com.decisiones.service.domain.model.DecisionDocument;
import com.decisiones.service.domain.valueobject.CategoriaTicket;
import com.decisiones.service.graphql.codegen.DecisionTO;
import com.decisiones.service.infrastructure.adapter.dto.in.AnalizarRequest;
import com.decisiones.service.infrastructure.adapter.mapper.DecisionMapper;
import com.decisiones.service.infrastructure.repository.DecisionRepository;
import com.trazabilidad.common.enums.EventType;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@ExtendWith(MockitoExtension.class)
class DecisionRestControllerTest {

    @Mock
    DecisionRepository decisionRepository;
    @Mock
    DecisionMapper decisionMapper;
    @Mock
    LayaDecisionService laya;
    @Mock
    DecisionService decisionService;

    @InjectMocks
    DecisionRestController controller;

    // =========================================================
    // listar(limit) — ahora usa findAllByOrderByFechaDecisionDesc(Pageable)
    // =========================================================

    @Test
    void listar_limit5_devuelve5() {
        givenFindAllRetorna(100);
        when(decisionMapper.toGraphQl(any())).thenReturn(new DecisionTO());

        StepVerifier.create(controller.listar(5))
                .expectNextCount(5)
                .verifyComplete();

        // Verifica que se pidió la página correcta
        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(decisionRepository).findAllByOrderByFechaDecisionDesc(captor.capture());
        assertThat(captor.getValue().getPageNumber()).isZero();
        assertThat(captor.getValue().getPageSize()).isEqualTo(5);
    }

    @Test
    void listar_limitNegativo_devuelveAlMenos1() {
        givenFindAllRetorna(100);
        when(decisionMapper.toGraphQl(any())).thenReturn(new DecisionTO());

        StepVerifier.create(controller.listar(-10))
                .expectNextCount(1)
                .verifyComplete();
    }

    @Test
    void listar_limitCero_devuelveAlMenos1() {
        givenFindAllRetorna(100);
        when(decisionMapper.toGraphQl(any())).thenReturn(new DecisionTO());

        StepVerifier.create(controller.listar(0))
                .expectNextCount(1)
                .verifyComplete();
    }

    @Test
    void listar_limitMuyGrande_seCapaEn200() {
        givenFindAllRetorna(500);
        when(decisionMapper.toGraphQl(any())).thenReturn(new DecisionTO());

        StepVerifier.create(controller.listar(5000))
                .expectNextCount(200)
                .verifyComplete();

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(decisionRepository).findAllByOrderByFechaDecisionDesc(captor.capture());
        assertThat(captor.getValue().getPageSize()).isEqualTo(200);
    }

    @Test
    void listar_limit500_defaultsYCap() {
        // limit=500 → max(1, min(500, 200)) = 200
        givenFindAllRetorna(500);
        when(decisionMapper.toGraphQl(any())).thenReturn(new DecisionTO());

        StepVerifier.create(controller.listar(500))
                .expectNextCount(200)
                .verifyComplete();
    }

    @Test
    void listar_repoDevuelveMenosQueElLimite_devuelveLoDisponible() {
        givenFindAllRetorna(3);
        when(decisionMapper.toGraphQl(any())).thenReturn(new DecisionTO());

        StepVerifier.create(controller.listar(50))
                .expectNextCount(3)
                .verifyComplete();
    }

    private void givenFindAllRetorna(int disponibles) {
        List<DecisionDocument> docs = IntStream.range(0, disponibles)
                .mapToObj(i -> new DecisionDocument())
                .toList();
        when(decisionRepository.findAllByOrderByFechaDecisionDesc(any(Pageable.class)))
                .thenAnswer(inv -> {
                    Pageable p = inv.getArgument(0);
                    int from = (int) p.getOffset();
                    int to = Math.min(from + p.getPageSize(), docs.size());
                    return from >= docs.size()
                            ? Flux.empty()
                            : Flux.fromIterable(docs.subList(from, to));
                });
    }

    // =========================================================
    // obtener(eventId)
    // =========================================================

    @Test
    void obtener_uuidValidoExistente_devuelve200ConBody() {
        UUID id = UUID.randomUUID();
        DecisionDocument doc = new DecisionDocument();
        DecisionTO dto = new DecisionTO();

        when(decisionRepository.findById(id)).thenReturn(Mono.just(doc));
        when(decisionMapper.toGraphQl(doc)).thenReturn(dto);

        StepVerifier.create(controller.obtener(id.toString()))
                .assertNext(resp -> {
                    assertThat(resp.getStatusCode().value()).isEqualTo(200);
                    assertThat(resp.getBody()).isSameAs(dto);
                })
                .verifyComplete();
    }

    @Test
    void obtener_uuidValidoNoExistente_devuelve404() {
        UUID id = UUID.randomUUID();
        when(decisionRepository.findById(id)).thenReturn(Mono.empty());

        StepVerifier.create(controller.obtener(id.toString()))
                .assertNext(resp -> assertThat(resp.getStatusCode().value()).isEqualTo(404))
                .verifyComplete();

        verifyNoInteractions(decisionMapper);
    }

    @Test
    void obtener_uuidInvalido_emiteIllegalArgumentException() {
        StepVerifier.create(controller.obtener("no-es-uuid"))
                .expectErrorSatisfies(err -> {
                    assertThat(err).isInstanceOf(IllegalArgumentException.class);
                    assertThat(err.getMessage()).contains("eventId no es un UUID válido");
                })
                .verify();

        verifyNoInteractions(decisionRepository, decisionMapper);
    }

    // =========================================================
    // analizar(request)
    // =========================================================

    @Test
    void analizar_happyPath_preparaYRegistra() {
        AnalizarRequest req = new AnalizarRequest(42L, "no puedo entrar");
        DecisionDocument doc = new DecisionDocument();
        DecisionDocument registrado = new DecisionDocument();
        DecisionTO dto = new DecisionTO();

        when(laya.decidir(42L, "no puedo entrar")).thenReturn(Mono.just(doc));
        when(decisionService.registrarDecision(any(DecisionDocument.class)))
                .thenReturn(Mono.just(registrado));
        when(decisionMapper.toGraphQl(registrado)).thenReturn(dto);

        StepVerifier.create(controller.analizar(req))
                .expectNext(dto)
                .verifyComplete();

        ArgumentCaptor<DecisionDocument> captor = ArgumentCaptor.forClass(DecisionDocument.class);
        verify(decisionService).registrarDecision(captor.capture());
        DecisionDocument preparado = captor.getValue();
        assertThat(preparado.getEventId()).isNotNull();
        assertThat(preparado.getEventType()).isEqualTo(EventType.TICKET_CLASIFICADO);
        assertThat(preparado.getOccurredAt()).isNotBlank();
        assertThat(preparado.getCodigo()).isEqualTo("MANUAL-42");
    }

    @Test
    void analizar_fallaElMotor_emiteError() {
        AnalizarRequest req = new AnalizarRequest(1L, "texto");
        when(laya.decidir(1L, "texto"))
                .thenReturn(Mono.error(new RuntimeException("motor caído")));

        StepVerifier.create(controller.analizar(req))
                .expectErrorMessage("motor caído")
                .verify();

        verifyNoInteractions(decisionService, decisionMapper);
    }

    // =========================================================
    // eliminar(eventId) — ahora con existsById + 404 real
    // =========================================================

    @Test
    void eliminar_existente_devuelve204() {
        UUID id = UUID.randomUUID();
        when(decisionRepository.existsById(id)).thenReturn(Mono.just(true));
        when(decisionRepository.deleteById(id)).thenReturn(Mono.empty());

        StepVerifier.create(controller.eliminar(id.toString()))
                .assertNext(resp -> assertThat(resp.getStatusCode().value()).isEqualTo(204))
                .verifyComplete();

        verify(decisionRepository).deleteById(id);
    }

    @Test
    void eliminar_noExistente_devuelve404() {
        UUID id = UUID.randomUUID();
        when(decisionRepository.existsById(id)).thenReturn(Mono.just(false));

        StepVerifier.create(controller.eliminar(id.toString()))
                .assertNext(resp -> assertThat(resp.getStatusCode().value()).isEqualTo(404))
                .verifyComplete();

        verify(decisionRepository).existsById(id);
        verifyNoMoreInteractions(decisionRepository);
    }

    @Test
    void eliminar_uuidInvalido_emiteIllegalArgumentException() {
        StepVerifier.create(controller.eliminar("no-uuid"))
                .expectErrorSatisfies(err -> assertThat(err).isInstanceOf(IllegalArgumentException.class))
                .verify();

        verifyNoInteractions(decisionRepository);
    }

    // =========================================================
    // estadisticas()
    // =========================================================

    @Test
    void estadisticas_agregaTodasLasCategorias() {
        CategoriaTicket[] cats = CategoriaTicket.values();
        for (int i = 0; i < cats.length; i++) {
            when(decisionRepository.countByCategoria(cats[i]))
                    .thenReturn(Mono.just((long) (i + 1)));
        }

        StepVerifier.create(controller.estadisticas())
                .assertNext(stats -> {
                    @SuppressWarnings("unchecked")
                    Map<String, Long> porCat = (Map<String, Long>) stats.get("porCategoria");
                    assertThat(porCat).hasSize(cats.length);
                    for (int i = 0; i < cats.length; i++) {
                        assertThat(porCat.get(cats[i].name())).isEqualTo((long) (i + 1));
                    }
                    long esperado = (long) cats.length * (cats.length + 1) / 2;
                    assertThat(stats.get("total")).isEqualTo(esperado);
                })
                .verifyComplete();
    }

    @Test
    void estadisticas_sinDatos_devuelveTotal0() {
        for (CategoriaTicket cat : CategoriaTicket.values()) {
            when(decisionRepository.countByCategoria(cat)).thenReturn(Mono.just(0L));
        }

        StepVerifier.create(controller.estadisticas())
                .assertNext(stats -> assertThat(stats.get("total")).isEqualTo(0L))
                .verifyComplete();
    }
}