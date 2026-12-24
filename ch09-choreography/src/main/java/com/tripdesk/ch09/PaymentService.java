package com.tripdesk.ch09;

import com.tripdesk.common.Event;
import com.tripdesk.common.Json;
import com.tripdesk.messaging.Inbox;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class PaymentService {

    static final long CARD_LIMIT_CENTS = 500_000;

    private final JdbcClient jdbc;
    private final Inbox inbox;
    private final Publisher publisher;

    PaymentService(JdbcClient jdbc, Inbox inbox, Publisher publisher) {
        this.jdbc = jdbc;
        this.inbox = inbox;
        this.publisher = publisher;
    }

    @Transactional
    @KafkaListener(id = "payment", groupId = "payment", topics = "hotel-events")
    void on(String payload) {
        Event event = Json.readEvent(payload);
        if (!event.type().equals("hotel.reserved")
                || !inbox.firstDelivery("payment", event.id())) {
            return;
        }
        Messages m = event.dataAs(Messages.class);
        if (m.amountCents() > CARD_LIMIT_CENTS) {
            publisher.publish("payment-events", "payment.declined",
                    m.because("card declined"));
            return;
        }
        jdbc.sql("insert into payment values (?, ?)")
                .params(m.bookingId(), m.amountCents()).update();
        publisher.publish("payment-events", "payment.completed", m);
    }
}
