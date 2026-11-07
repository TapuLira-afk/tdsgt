package com.decisiones.service.domain.valueobject;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.Test;

class CategoriaTicketTest {

    @ParameterizedTest
    @CsvSource({
            "soporte, SOPORTE",
            "SOPORTE, SOPORTE",
            "Ventas, VENTAS",
            " facturacion , FACTURACION",
            "informatica, INFORMATICA" })
    @DisplayName("desdeTexto acepta el valor y el nombre del enum, sin distinguir mayúsculas")
    void desdeTexto(String entrada, CategoriaTicket esperado) {
        assertThat(CategoriaTicket.desdeTexto(entrada)).isEqualTo(esperado);
    }

    @Test
    @DisplayName("desdeTexto devuelve null para valores vacíos o desconocidos")
    void desdeTextoInvalido() {
        assertThat(CategoriaTicket.desdeTexto(null)).isNull();
        assertThat(CategoriaTicket.desdeTexto("")).isNull();
        assertThat(CategoriaTicket.desdeTexto("marketing")).isNull();
    }

    @Test
    @DisplayName("Cada categoría expone su valor persistido y su descripción")
    void valores() {
        assertThat(CategoriaTicket.SOPORTE.getValor()).isEqualTo("soporte");
        assertThat(CategoriaTicket.VENTAS.getValor()).isEqualTo("ventas");
        assertThat(CategoriaTicket.FACTURACION.getValor()).isEqualTo("facturacion");
        assertThat(CategoriaTicket.INFORMATICA.getValor()).isEqualTo("informatica");
        assertThat(CategoriaTicket.SOPORTE.getDescripcion()).isNotBlank();
    }
}
