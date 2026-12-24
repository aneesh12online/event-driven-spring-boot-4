package com.tripdesk.ch18;

import com.tripdesk.ch17.StoredEvent;
import com.tripdesk.common.Json;
import tools.jackson.databind.node.ObjectNode;

/** Rewrites old payloads to the newest shape while reading. */
public final class Upcasters {

    public static StoredEvent upcast(StoredEvent event) {
        if (event.type().equals("booking-requested") && event.schema() == 1) {
            ObjectNode data = (ObjectNode) Json.MAPPER.readTree(event.data());
            data.put("currency", "EUR"); // v1 bookings were all in euros
            return new StoredEvent(event.globalSeq(), event.streamId(), event.version(),
                    event.type(), 2, Json.write(data));
        }
        return event;
    }

    private Upcasters() {
    }
}
