package com.tripdesk.ch02;

import static org.assertj.core.api.Assertions.assertThat;

import com.tripdesk.common.Event;
import com.tripdesk.common.Json;
import org.junit.jupiter.api.Test;

class CompatibilityTest {

    @Test
    void newConsumerReadsOldEvent() {
        String old = """
                {"bookingId":"b1","traveller":"Mia","amountCents":42000}""";

        var event = Json.MAPPER.readValue(old, BookingCreatedV2.class);

        assertThat(event.currency()).isEqualTo("EUR");
    }

    @Test
    void oldConsumerReadsNewEvent() {
        var newer = new BookingCreatedV2("b1", "Mia", 42_000, "CHF");

        var event = Json.MAPPER.readValue(Json.write(newer), BookingCreatedV1.class);

        assertThat(event.amountCents()).isEqualTo(42_000);
    }

    @Test
    void envelopeMapsToCloudEvents() {
        var event = Event.of("booking.created", "b1",
                new BookingCreatedV1("b1", "Mia", 42_000));

        String json = CloudEvent.toJson(event);

        assertThat(json).contains("\"specversion\":\"1.0\"",
                "com.tripdesk.booking.created.v1", "\"subject\":\"b1\"");
    }
}
