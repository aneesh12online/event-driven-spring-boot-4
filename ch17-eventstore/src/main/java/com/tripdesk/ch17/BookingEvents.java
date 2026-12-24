package com.tripdesk.ch17;

import com.tripdesk.ch16.BookingEvent;
import com.tripdesk.common.Json;
import java.util.Map;

/** Maps Java types to stored names, so classes can be renamed freely. */
public final class BookingEvents {

    private static final Map<String, Class<? extends BookingEvent>> TYPES = Map.of(
            "booking-requested", BookingEvent.Requested.class,
            "booking-paid", BookingEvent.Paid.class,
            "booking-cancelled", BookingEvent.Cancelled.class);

    public static NewEvent toStored(BookingEvent event) {
        String type = TYPES.entrySet().stream()
                .filter(e -> e.getValue() == event.getClass())
                .map(Map.Entry::getKey)
                .findFirst().orElseThrow();
        return new NewEvent(type, 1, Json.write(event));
    }

    public static BookingEvent fromStored(StoredEvent stored) {
        return Json.MAPPER.readValue(stored.data(), TYPES.get(stored.type()));
    }

    private BookingEvents() {
    }
}
