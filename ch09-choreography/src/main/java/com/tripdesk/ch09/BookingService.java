package com.tripdesk.ch09;

import com.tripdesk.common.Event;
import com.tripdesk.common.Json;
import com.tripdesk.messaging.Inbox;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookingService {

    private final JdbcClient jdbc;
    private final Inbox inbox;
    private final Publisher publisher;

    BookingService(JdbcClient jdbc, Inbox inbox, Publisher publisher) {
        this.jdbc = jdbc;
        this.inbox = inbox;
        this.publisher = publisher;
    }

    @Transactional
    public UUID request(String traveller, String city, long amountCents) {
        UUID id = UUID.randomUUID();
        jdbc.sql("insert into booking values (?, ?, 'PENDING', null)")
                .params(id, traveller).update();
        publisher.publish("booking-events", "booking.requested",
                new Messages(id, traveller, city, amountCents, null));
        return id;
    }

    public String status(UUID id) {
        return jdbc.sql("select status from booking where id = ?")
                .param(id).query(String.class).single();
    }

    @Transactional
    @KafkaListener(id = "booking-payment", groupId = "booking", topics = "payment-events")
    void onPayment(String payload) {
        Event event = Json.readEvent(payload);
        if (event.type().equals("payment.completed")
                && inbox.firstDelivery("booking", event.id())) {
            finish(event.dataAs(Messages.class), "CONFIRMED");
        }
    }

    @Transactional
    @KafkaListener(id = "booking-failures", groupId = "booking-failures",
            topics = {"flight-events", "hotel-events"})
    void onFailure(String payload) {
        Event event = Json.readEvent(payload);
        boolean over = event.type().equals("flight.cancelled")
                || event.type().equals("flight.rejected");
        if (over && inbox.firstDelivery("booking", event.id())) {
            finish(event.dataAs(Messages.class), "REJECTED");
        }
    }

    private void finish(Messages m, String status) {
        // "where status = 'PENDING'" keeps a late message from reopening a booking
        jdbc.sql("""
                update booking set status = ?, reason = ?
                where id = ? and status = 'PENDING'""")
                .params(status, m.reason(), m.bookingId()).update();
    }
}
