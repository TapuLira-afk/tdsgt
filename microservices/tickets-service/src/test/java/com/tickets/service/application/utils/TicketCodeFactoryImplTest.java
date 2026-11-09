package com.tickets.service.application.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.tickets.service.application.utils.TicketCodeFactoryImpl;

import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;

@ExtendWith(MockitoExtension.class)
class TicketCodeFactoryImplTest {

    private static final String SEQ_SQL = "SELECT nextval('ticket_codigo_seq')";

    @Mock
    private EntityManager entityManager;

    @Mock
    private Query query;

    private TicketCodeFactoryImpl factory;

    @BeforeEach
    void setUp() {
        factory = new TicketCodeFactoryImpl(entityManager);
    }

    @Test
    void generarCodigo_shouldReturnFormattedCodeWithCurrentYearAndPaddedSequence() {
        when(entityManager.createNativeQuery(SEQ_SQL)).thenReturn(query);
        when(query.getSingleResult()).thenReturn(42L);

        String codigo = factory.generarCodigo();

        int year = LocalDate.now().getYear();
        assertEquals("TCK-%d-000042".formatted(year), codigo);
    }

    @Test
    void generarCodigo_shouldMatchExpectedPattern() {
        when(entityManager.createNativeQuery(anyString())).thenReturn(query);
        when(query.getSingleResult()).thenReturn(1L);

        String codigo = factory.generarCodigo();

        assertTrue(codigo.matches("TCK-\\d{4}-\\d{6}"));
        assertTrue(codigo.endsWith("-000001"));
    }

    @Test
    void generarCodigo_shouldNotTruncateWhenSequenceExceedsSixDigits() {
        when(entityManager.createNativeQuery(anyString())).thenReturn(query);
        when(query.getSingleResult()).thenReturn(1234567L);

        String codigo = factory.generarCodigo();

        assertTrue(codigo.endsWith("-1234567"));
    }

    @Test
    void generarCodigo_shouldUseSequenceQueryOnce() {
        when(entityManager.createNativeQuery(anyString())).thenReturn(query);
        when(query.getSingleResult()).thenReturn(5L);

        factory.generarCodigo();

        verify(entityManager, times(1)).createNativeQuery(SEQ_SQL);
        verify(query, times(1)).getSingleResult();
    }

    @Test
    void generarCodigo_shouldProduceIncreasingCodesWithSuccessiveSequenceValues() {
        when(entityManager.createNativeQuery(anyString())).thenReturn(query);
        when(query.getSingleResult()).thenReturn(1L, 2L, 3L);

        String c1 = factory.generarCodigo();
        String c2 = factory.generarCodigo();
        String c3 = factory.generarCodigo();

        assertTrue(c1.endsWith("-000001"));
        assertTrue(c2.endsWith("-000002"));
        assertTrue(c3.endsWith("-000003"));
    }

    @Test
    void generarCodigo_shouldPropagateExceptionFromEntityManager() {
        when(entityManager.createNativeQuery(anyString()))
                .thenThrow(new RuntimeException("DB down"));

        RuntimeException ex = assertThrows(RuntimeException.class, () -> factory.generarCodigo());
        assertEquals("DB down", ex.getMessage());
    }
}