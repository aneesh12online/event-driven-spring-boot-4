package com.tripdesk.common;

import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

public final class Json {

    public static final JsonMapper MAPPER = JsonMapper.builder()
            // tolerant reader: new fields must not break old consumers
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .build();

    public static String write(Object value) {
        return MAPPER.writeValueAsString(value);
    }

    public static Event readEvent(String json) {
        return MAPPER.readValue(json, Event.class);
    }

    private Json() {
    }
}
