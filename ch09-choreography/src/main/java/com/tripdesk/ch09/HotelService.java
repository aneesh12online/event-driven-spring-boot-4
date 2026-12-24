package com.tripdesk.ch09;

import com.tripdesk.common.Event;
import com.tripdesk.common.Json;
import com.tripdesk.messaging.Inbox;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class HotelService {

    private final JdbcClient jdbc;
    private final Inbox inbox;
    private final Publisher publisher;

    HotelService(JdbcClient jdbc, Inbox inbox, Publisher publisher) {
        this.jdbc = jdbc;
        this.inbox = inbox;
        this.publisher = publisher;
    }

    @Transactional
    @KafkaListener(id = "hotel", groupId = "hotel",
            topics = {"flight-events", "payment-events"})
    void on(String payload) {
        Event event = Json.readEvent(payload);
        switch (event.type()) {
            case "flight.reserved" -> {
                if (inbox.firstDelivery("hotel", event.id())) {
                    reserve(event.dataAs(Messages.class));
                }
            }
            case "payment.declined" -> {
                if (inbox.firstDelivery("hotel", event.id())) {
                    cancel(event.dataAs(Messages.class));
                }
            }
            default -> { }
        }
    }

    private void reserve(Messages m) {
        if (m.city().equals("Atlantis")) {
            publisher.publish("hotel-events", "hotel.rejected",
                    m.because("no rooms in " + m.city()));
            return;
        }
        jdbc.sql("insert into hotel_room values (?, 'HELD')")
                .param(m.bookingId()).update();
        publisher.publish("hotel-events", "hotel.reserved", m);
    }

    private void cancel(Messages m) {
        jdbc.sql("update hotel_room set status = 'RELEASED' where booking_id = ?")
                .param(m.bookingId()).update();
        publisher.publish("hotel-events", "hotel.cancelled", m);
    }
}
