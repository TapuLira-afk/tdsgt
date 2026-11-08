package com.decisiones.service.application.utils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.decisiones.service.domain.valueobject.CategoriaTicket;
import com.decisiones.service.domain.valueobject.UrgenciaTicket;

class LayaQuestionFactoryTest {

    private final LayaQuestionFactory factory = new LayaQuestionFactory();

    // =========================================================
    // Estructura general
    // =========================================================

    @Test
    void construir_devuelveDosPreguntasCategoriaYUrgencia() {
        Map<String, Object> questions = factory.construir();

        assertThat(questions).containsOnlyKeys("categoria", "urgencia");
        assertThat(questions).hasSize(2);
    }

    @Test
    void construir_cadaLlamadaDevuelveUnMapaNuevoYIndependiente() {
        Map<String, Object> primera = factory.construir();
        Map<String, Object> segunda = factory.construir();

        // Son instancias distintas
        assertThat(primera).isNotSameAs(segunda);

        // Pero con el mismo contenido
        assertThat(primera).isEqualTo(segunda);

        // Mutar una no afecta a la otra (questions es LinkedHashMap nuevo cada vez)
        primera.put("extra", "X");
        assertThat(segunda).doesNotContainKey("extra");
    }

    // =========================================================
    // Pregunta de categoría
    // =========================================================

    @Test
    @SuppressWarnings("unchecked")
    void construir_categoriaEsTipoChoiceConInstrucciones() {
        Map<String, Object> categoria = (Map<String, Object>) factory.construir().get("categoria");

        assertThat(categoria).containsEntry("type", "choice");
        assertThat(categoria.get("instructions"))
                .asString()
                .isNotBlank()
                .contains("departamento");
    }

    @Test
    @SuppressWarnings("unchecked")
    void construir_categoriaContieneTodasLasCategoriasConSuDescripcion() {
        Map<String, Object> categoria = (Map<String, Object>) factory.construir().get("categoria");
        Map<String, String> criteria = (Map<String, String>) categoria.get("criteria");

        assertThat(criteria).hasSize(CategoriaTicket.values().length);
        for (CategoriaTicket c : CategoriaTicket.values()) {
            assertThat(criteria).containsEntry(c.name(), c.getDescripcion());
        }
    }

    @Test
    @SuppressWarnings("unchecked")
    void construir_categoriaPreservaOrdenDelEnum() {
        Map<String, Object> categoria = (Map<String, Object>) factory.construir().get("categoria");
        Map<String, String> criteria = (Map<String, String>) categoria.get("criteria");

        List<String> esperado = Arrays.stream(CategoriaTicket.values())
                .map(CategoriaTicket::name)
                .toList();

        assertThat(criteria.keySet()).containsExactlyElementsOf(esperado);
    }

    @Test
    @SuppressWarnings("unchecked")
    void construir_categoriaCriteriaEsInmutable() {
        Map<String, Object> categoria = (Map<String, Object>) factory.construir().get("categoria");
        Map<String, String> criteria = (Map<String, String>) categoria.get("criteria");

        assertThatThrownBy(() -> criteria.put("X", "Y"))
                .isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> criteria.remove("SOPORTE"))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    // =========================================================
    // Pregunta de urgencia
    // =========================================================

    @Test
    @SuppressWarnings("unchecked")
    void construir_urgenciaEsTipoScoreConInstrucciones() {
        Map<String, Object> urgencia = (Map<String, Object>) factory.construir().get("urgencia");

        assertThat(urgencia).containsEntry("type", "score");
        assertThat(urgencia.get("instructions"))
                .asString()
                .isNotBlank()
                .contains("urgencia");
    }

    @Test
    @SuppressWarnings("unchecked")
    void construir_urgenciaContieneTodasLasDescripcionesEnOrden() {
        Map<String, Object> urgencia = (Map<String, Object>) factory.construir().get("urgencia");
        List<String> criteria = (List<String>) urgencia.get("criteria");

        List<String> esperado = Arrays.stream(UrgenciaTicket.values())
                .map(UrgenciaTicket::getDescripcion)
                .toList();

        assertThat(criteria)
                .hasSize(UrgenciaTicket.values().length)
                .containsExactlyElementsOf(esperado);
    }

    @Test
    @SuppressWarnings("unchecked")
    void construir_urgenciaCriteriaEsInmutable() {
        Map<String, Object> urgencia = (Map<String, Object>) factory.construir().get("urgencia");
        List<String> criteria = (List<String>) urgencia.get("criteria");

        assertThatThrownBy(() -> criteria.add("extra"))
                .isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> criteria.remove(0))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    // =========================================================
    // Contrato de tipos
    // =========================================================

    @Test
    @SuppressWarnings("unchecked")
    void construir_criteriaTieneLosTiposEsperadosPorLaya() {
        Map<String, Object> questions = factory.construir();

        // Categoría → Map<String, String> (nombre → descripción)
        Object catCriteria = ((Map<String, Object>) questions.get("categoria")).get("criteria");
        assertThat(catCriteria).isInstanceOf(Map.class);
        ((Map<String, String>) catCriteria).forEach((k, v) -> {
            assertThat(k).isInstanceOf(String.class);
            assertThat(v).isInstanceOf(String.class);
        });

        // Urgencia → List<String> (descripciones)
        Object urgCriteria = ((Map<String, Object>) questions.get("urgencia")).get("criteria");
        assertThat(urgCriteria).isInstanceOf(List.class);
        assertThat((List<String>) urgCriteria).allSatisfy(d -> assertThat(d).isInstanceOf(String.class));
    }
}