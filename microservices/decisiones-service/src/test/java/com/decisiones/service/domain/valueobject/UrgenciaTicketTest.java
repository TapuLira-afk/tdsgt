package com.decisiones.service.domain.valueobject;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class UrgenciaTicketTest {

    @ParameterizedTest
    @CsvSource({
            "0.0, NIVEL_1",
            "1.0, NIVEL_2",
            "2.0, NIVEL_3",
            "3.0, NIVEL_4",
            "4.0, NIVEL_5",
            "4.4, NIVEL_5",
            "-1.0, NIVEL_1",
            "9.0, NIVEL_5" })
    @DisplayName("desdeScoreLaya redondea y acota el score al rango 0..4")
    void desdeScoreLaya(double score, UrgenciaTicket esperado) {
        assertThat(UrgenciaTicket.desdeScoreLaya(score)).isEqualTo(esperado);
    }

    @Test
    @DisplayName("desdeValor mapea el entero persistido y devuelve null fuera de rango")
    void desdeValor() {
        assertThat(UrgenciaTicket.desdeValor(1)).isEqualTo(UrgenciaTicket.NIVEL_1);
        assertThat(UrgenciaTicket.desdeValor(5)).isEqualTo(UrgenciaTicket.NIVEL_5);
        assertThat(UrgenciaTicket.desdeValor(0)).isNull();
        assertThat(UrgenciaTicket.desdeValor(6)).isNull();
    }

    @Test
    @DisplayName("Los valores 1..5 se corresponden con los nombres NIVEL_1..NIVEL_5")
    void valores() {
        for (UrgenciaTicket u : UrgenciaTicket.values()) {
            assertThat(u.getValor()).isEqualTo(u.ordinal() + 1);
            assertThat(u.getDescripcion()).isNotBlank();
        }
    }
}
