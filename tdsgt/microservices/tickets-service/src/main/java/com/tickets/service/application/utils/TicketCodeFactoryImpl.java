package com.tickets.service.application.utils;

import java.time.LocalDate;

import org.springframework.stereotype.Component;

import com.tickets.service.application.usecases.TicketCodeFactory;

import jakarta.persistence.EntityManager;

@Component
public class TicketCodeFactoryImpl implements TicketCodeFactory {

    private final EntityManager entityManager;

    public TicketCodeFactoryImpl(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    public String generarCodigo() {
        Long numAfter = (Long) entityManager
                .createNativeQuery("SELECT nextval('ticket_codigo_seq')")
                .getSingleResult();
        int year = LocalDate.now().getYear();
        return "TCK-%d-%06d".formatted(year, numAfter);
    }
}
