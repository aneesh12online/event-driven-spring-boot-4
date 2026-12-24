package com.tripdesk.ch09;

import com.tripdesk.common.Event;
import com.tripdesk.messaging.Outbox;
import org.springframework.stereotype.Component;

@Component
class Publisher {

    private final Outbox outbox;

    Publisher(Outbox outbox) {
        this.outbox = outbox;
    }

    void publish(String topic, String type, Messages data) {
        outbox.append(topic, Event.of(type, data.bookingId().toString(), data));
    }
}
