package com.decisiones.service.infrastructure.adapter.controller;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;

import com.decisiones.service.application.usecases.DecisionService;
import com.decisiones.service.application.usecases.LayaDecisionService;
import com.decisiones.service.domain.model.DecisionDocument;
import com.decisiones.service.graphql.codegen.DecisionTO;
import com.decisiones.service.infrastructure.adapter.mapper.DecisionMapper;
import com.decisiones.service.infrastructure.repository.DecisionRepository;
import com.trazabilidad.common.enums.EventType;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DecisionGraphQlControllerTest {

    @Mock
    DecisionRepository decisionRepository;
    @Mock
    DecisionMapper decisionMapper;
    @Mock
    LayaDecisionService laya;
    @Mock
    DecisionService decisionService;

    @InjectMocks
    DecisionGraphQlController controller;

    // =========================================================
    // decision(eventId)
    // =========================================================

    @Test
    void decision_uuidValido_devuelveMonoMapeado() {
        UUID eventId = UUID.randomUUID();
        DecisionDocument doc = new DecisionDocument();
        DecisionTO dto = new DecisionTO();

        when(decisionRepository.findById(eventId)).thenReturn(Mono.just(doc));
        when(decisionMapper.toGraphQl(doc)).thenReturn(dto);

        StepVerifier.create(controller.decision(eventId.toString()))
                .expectNext(dto)
                .verifyComplete();

        verify(decisionRepository).findById(eventId);
        verify(decisionMapper).toGraphQl(doc);
    }

    @Test
    void decision_uuidInvalido_emiteIllegalArgumentException() {
        StepVerifier.create(controller.decision("no-es-uuid"))
                .expectErrorSatisfies(err -> {
                    assertThat(err).isInstanceOf(IllegalArgumentException.class);
                    assertThat(err.getMessage()).contains("eventId no es un UUID válido");
                })
                .verify();

        verifyNoInteractions(decisionRepository, decisionMapper);
    }

    @Test
    void decision_noEncontrada_emiteVacio() {
        UUID eventId = UUID.randomUUID();
        when(decisionRepository.findById(eventId)).thenReturn(Mono.empty());

        StepVerifier.create(controller.decision(eventId.toString()))
                .verifyComplete();

        verifyNoInteractions(decisionMapper);
    }

    // =========================================================
    // decisiones(limit)
    // =========================================================

    @Test
    void decisiones_limitNulo_usa20PorDefecto() {
        givenRepositorioConDocumentos(25);
        when(decisionMapper.toGraphQl(any())).thenReturn(new DecisionTO());

        StepVerifier.create(controller.decisiones(null))
                .expectNextCount(20)
                .verifyComplete();
    }

    @Test
    void decisiones_limitCero_usa20PorDefecto() {
        givenRepositorioConDocumentos(25);
        when(decisionMapper.toGraphQl(any())).thenReturn(new DecisionTO());

        StepVerifier.create(controller.decisiones(0))
                .expectNextCount(20)
                .verifyComplete();
    }

    @Test
    void decisiones_limitNegativo_usa20PorDefecto() {
        givenRepositorioConDocumentos(25);
        when(decisionMapper.toGraphQl(any())).thenReturn(new DecisionTO());

        StepVerifier.create(controller.decisiones(-5))
                .expectNextCount(20)
                .verifyComplete();
    }

    @Test
    void decisiones_limitMayorA200_seCapaEn200() {
        givenRepositorioConDocumentos(250);
        when(decisionMapper.toGraphQl(any())).thenReturn(new DecisionTO());

        StepVerifier.create(controller.decisiones(500))
                .expectNextCount(200)
                .verifyComplete();
    }

    @Test
    void decisiones_limitValido_respetaElLimite() {
        givenRepositorioConDocumentos(10);
        when(decisionMapper.toGraphQl(any())).thenReturn(new DecisionTO());

        StepVerifier.create(controller.decisiones(3))
                .expectNextCount(3)
                .verifyComplete();
    }

    private void givenRepositorioConDocumentos(int count) {
        List<DecisionDocument> docs = IntStream.range(0, count)
                .mapToObj(i -> new DecisionDocument())
                .toList();
        when(decisionRepository.findAll()).thenReturn(Flux.fromIterable(docs));
    }

    // =========================================================
    // analizar(ticketId, texto)
    // =========================================================

    @Test
    void analizar_ticketNulo_emiteIllegalArgumentException() {
        StepVerifier.create(controller.analizar(null, "texto"))
                .expectErrorSatisfies(err -> {
                    assertThat(err).isInstanceOf(IllegalArgumentException.class);
                    assertThat(err.getMessage()).contains("ticketId es obligatorio");
                })
                .verify();

        verifyNoInteractions(laya, decisionService, decisionMapper);
    }

    @Test
    void analizar_happyPath_preparaDocumentoYLoRegistra() {
        long ticketId = 42L;
        String texto = "no puedo entrar al portal";
        DecisionDocument doc = new DecisionDocument();
        DecisionDocument registrado = new DecisionDocument();
        DecisionTO dto = new DecisionTO();

        when(laya.decidir(ticketId, texto)).thenReturn(Mono.just(doc));
        when(decisionService.registrarDecision(any(DecisionDocument.class)))
                .thenReturn(Mono.just(registrado));
        when(decisionMapper.toGraphQl(registrado)).thenReturn(dto);

        StepVerifier.create(controller.analizar(ticketId, texto))
                .expectNext(dto)
                .verifyComplete();

        ArgumentCaptor<DecisionDocument> captor = ArgumentCaptor.forClass(DecisionDocument.class);
        verify(decisionService).registrarDecision(captor.capture());

        DecisionDocument preparado = captor.getValue();
        assertThat(preparado).isSameAs(doc); // prepararManual muta el mismo objeto
        assertThat(preparado.getEventId()).isNotNull();
        assertThat(preparado.getEventType()).isEqualTo(EventType.TICKET_CLASIFICADO);
        assertThat(preparado.getOccurredAt()).isNotBlank();
        assertThat(preparado.getCodigo()).isEqualTo("MANUAL-" + ticketId);
    }

    @Test
    void analizar_duplicateKey_seTransformaEnIllegalState() {
        long ticketId = 7L;
        DecisionDocument doc = new DecisionDocument();

        when(laya.decidir(ticketId, "x")).thenReturn(Mono.just(doc));
        when(decisionService.registrarDecision(any(DecisionDocument.class)))
                .thenReturn(Mono.error(new DuplicateKeyException("duplicado")));

        StepVerifier.create(controller.analizar(ticketId, "x"))
                .expectErrorSatisfies(err -> {
                    assertThat(err).isInstanceOf(IllegalStateException.class);
                    assertThat(err.getMessage()).contains("ya tiene una decisión registrada");
                })
                .verify();

        verifyNoInteractions(decisionMapper);
    }
}