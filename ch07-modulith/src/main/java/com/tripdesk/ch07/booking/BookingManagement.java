package com.tripdesk.ch07.booking;

import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookingManagement {

    private final JdbcClient jdbc;
    private final ApplicationEventPublisher events;

    BookingManagement(JdbcClient jdbc, ApplicationEventPublisher events) {
        this.jdbc = jdbc;
        this.events = events;
    }

    @Transactional
    public UUID confirm(String traveller) {
        UUID id = UUID.randomUUID();
        jdbc.sql("insert into booking values (?, ?)").params(id, traveller).update();
        events.publishEvent(new BookingConfirmed(id, traveller));
        return id;
    }
}
