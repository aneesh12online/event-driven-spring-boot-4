package com.tripdesk.ch02;

import com.tripdesk.common.Event;
import com.tripdesk.common.Json;
import java.util.LinkedHashMap;
import java.util.Map;

/** Renders our envelope as a CloudEvents 1.0 structured-mode JSON document. */
public final class CloudEvent {

    public static String toJson(Event event) {
        Map<String, Object> ce = new LinkedHashMap<>();
        ce.put("specversion", "1.0");
        ce.put("id", event.id().toString());
        ce.put("source", "/tripdesk/booking");
        ce.put("type", "com.tripdesk." + event.type() + ".v" + event.version());
        ce.put("subject", event.aggregateId());
        ce.put("time", event.occurredAt().toString());
        ce.put("datacontenttype", "application/json");
        ce.put("data", event.data());
        return Json.write(ce);
    }

    private CloudEvent() {
    }
}
