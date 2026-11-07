package com.decisiones.service.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.reactive.function.client.WebClient;

import com.decisiones.service.application.utils.LayaQuestionFactory;
import com.decisiones.service.domain.model.DecisionDocument;
import com.decisiones.service.domain.valueobject.CategoriaTicket;
import com.decisiones.service.domain.valueobject.UrgenciaTicket;

class LayaDecisionServiceImplTest {

    private LayaDecisionServiceImpl service(String baseUrl) {
        return new LayaDecisionServiceImpl(new LayaQuestionFactory(), WebClient.builder(), baseUrl);
    }

    @Test
    @DisplayName("Un texto vacío devuelve el fallback sin llamar a Laya")
    void textoVacioDevuelveFallback() {
        DecisionDocument doc = service("http://127.0.0.1:1").decidir(1L, "   ").block();

        assertThat(doc).isNotNull();
        assertThat(doc.getTicketId()).isEqualTo(1L);
        assertThat(doc.getCategoria()).isEqualTo(CategoriaTicket.SOPORTE);
        assertThat(doc.getUrgencia()).isEqualTo(UrgenciaTicket.NIVEL_3);
        assertThat(doc.getProbabilidad()).isZero();
        assertThat(doc.getFechaDecision()).isNotNull();
    }

    @Test
    @DisplayName("Si Laya no responde se aplica el fallback tras los reintentos")
    void layaCaidaDevuelveFallback() {
        DecisionDocument doc = service("http://127.0.0.1:1").decidir(2L, "no puedo facturar").block();

        assertThat(doc).isNotNull();
        assertThat(doc.getTicketId()).isEqualTo(2L);
        assertThat(doc.getCategoria()).isEqualTo(CategoriaTicket.SOPORTE);
        assertThat(doc.getUrgencia()).isEqualTo(UrgenciaTicket.NIVEL_3);
    }

    @Test
    @DisplayName("El question factory genera una pregunta de categoría y otra de urgencia")
    void questionFactory() {
        var questions = new LayaQuestionFactory().construir();

        assertThat(questions).containsKeys("categoria", "urgencia");
    }
}
