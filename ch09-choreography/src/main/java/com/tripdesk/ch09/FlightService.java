package com.tripdesk.ch09;

import com.tripdesk.common.Event;
import com.tripdesk.common.Json;
import com.tripdesk.messaging.Inbox;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class FlightService {

    private final JdbcClient jdbc;
    private final Inbox inbox;
    private final Publisher publisher;

    FlightService(JdbcClient jdbc, Inbox inbox, Publisher publisher) {
        this.jdbc = jdbc;
        this.inbox = inbox;
        this.publisher = publisher;
    }

    @Transactional
    @KafkaListener(id = "flight", groupId = "flight",
            topics = {"booking-events", "hotel-events"})
    void on(String payload) {
        Event event = Json.readEvent(payload);
        switch (event.type()) {
            case "booking.requested" -> {
                if (inbox.firstDelivery("flight", event.id())) {
                    reserve(event.dataAs(Messages.class));
                }
            }
            case "hotel.rejected", "hotel.cancelled" -> {
                if (inbox.firstDelivery("flight", event.id())) {
                    cancel(event.dataAs(Messages.class));
                }
            }
            default -> { }
        }
    }

    private void reserve(Messages m) {
        jdbc.sql("insert into flight_seat values (?, 'HELD')")
                .param(m.bookingId()).update();
        publisher.publish("flight-events", "flight.reserved", m);
    }

    /** Compensation: a new transaction that undoes the reservation. */
    private void cancel(Messages m) {
        jdbc.sql("update flight_seat set status = 'RELEASED' where booking_id = ?")
                .param(m.bookingId()).update();
        publisher.publish("flight-events", "flight.cancelled", m);
    }
}
