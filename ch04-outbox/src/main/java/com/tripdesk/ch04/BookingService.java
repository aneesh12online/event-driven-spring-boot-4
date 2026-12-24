package com.tripdesk.ch04;

import com.tripdesk.common.Event;
import com.tripdesk.messaging.Outbox;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookingService {

    public record BookingCreated(UUID bookingId, String traveller, long amountCents) {
    }

    private final JdbcClient jdbc;
    private final Outbox outbox;

    BookingService(JdbcClient jdbc, Outbox outbox) {
        this.jdbc = jdbc;
        this.outbox = outbox;
    }

    @Transactional
    public UUID book(String traveller, long amountCents) {
        UUID id = UUID.randomUUID();
        jdbc.sql("insert into booking values (?, ?, ?, 'PENDING')")
                .params(id, traveller, amountCents)
                .update();
        outbox.append("booking-events", Event.of("booking.created", id.toString(),
                new BookingCreated(id, traveller, amountCents)));
        return id;
    }
}
