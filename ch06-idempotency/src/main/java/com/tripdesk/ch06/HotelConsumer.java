package com.tripdesk.ch06;

import com.tripdesk.common.Event;
import com.tripdesk.common.Json;
import com.tripdesk.messaging.Inbox;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class HotelConsumer {

    public record StayRequested(UUID bookingId, int nights) {
    }

    private final Inbox inbox;
    private final JdbcClient jdbc;

    HotelConsumer(Inbox inbox, JdbcClient jdbc) {
        this.inbox = inbox;
        this.jdbc = jdbc;
    }

    @Transactional
    @KafkaListener(topics = "stay-requests", groupId = "hotel")
    public void on(String payload) {
        Event event = Json.readEvent(payload);
        if (!inbox.firstDelivery("hotel", event.id())) {
            return; // a redelivery: the work is already committed
        }
        StayRequested stay = event.dataAs(StayRequested.class);
        if (stay.nights() <= 0) {
            throw new InvalidStayException("nights must be positive");
        }
        jdbc.sql("insert into hotel_reservation values (?, ?)")
                .params(stay.bookingId(), stay.nights())
                .update();
        jdbc.sql("update room_counter set free = free - 1 where hotel = 'central'")
                .update();
    }
}
