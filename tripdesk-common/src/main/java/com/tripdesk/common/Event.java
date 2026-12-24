package com.tripdesk.common;

import java.time.Instant;
import java.util.UUID;
import tools.jackson.databind.JsonNode;

/** The envelope every TripDesk message travels in. */
public record Event(
        UUID id,            // unique per event, used to drop duplicates
        String type,        // e.g. "booking.created"
        int version,        // schema version of the data
        String aggregateId, // message key: keeps one booking's events in order
        Instant occurredAt,
        JsonNode data) {

    public static Event of(String type, String aggregateId, Object data) {
        return new Event(UUID.randomUUID(), type, 1, aggregateId,
                Instant.now(), Json.MAPPER.valueToTree(data));
    }

    public <T> T dataAs(Class<T> target) {
        return Json.MAPPER.treeToValue(data, target);
    }
}
