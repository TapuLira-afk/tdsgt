package com.tickets.service.application.usecases;

public interface TicketProducerService {
    void sendFileCreateMessage(Object message);

    void sendPaymentUpdate(Object message);
}
