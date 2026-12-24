package com.tripdesk.ch20;

import static org.assertj.core.api.Assertions.assertThat;

import com.tripdesk.ch04.BookingService.BookingCreated;
import com.tripdesk.common.Event;
import com.tripdesk.common.Json;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** The consumer lists what it reads; the producer's build checks it. */
class ContractTest {

    /** Owned by the hotel team and shared with the producer as a file. */
    private static final String HOTEL_NEEDS = """
            {"bookingId":"STRING","traveller":"STRING"}""";

    @Test
    void bookingCreatedStillHasWhatTheHotelReads() {
        Event event = Event.of("booking.created", "b1",
                new BookingCreated(UUID.randomUUID(), "Mia", 1));
        JsonNode actual = Json.MAPPER.readTree(Json.write(event)).get("data");

        for (var field : Json.MAPPER.readTree(HOTEL_NEEDS).properties()) {
            assertThat(actual.has(field.getKey()))
                    .as("field " + field.getKey()).isTrue();
            assertThat(actual.get(field.getKey()).getNodeType().name())
                    .isEqualTo(field.getValue().stringValue());
        }
    }
}
