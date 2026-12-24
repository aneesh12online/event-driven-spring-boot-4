package com.tripdesk.ch21;

import io.micrometer.tracing.Tracer;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class Listener {

    private final Tracer tracer;
    private final List<String> traceIds = new CopyOnWriteArrayList<>();

    Listener(Tracer tracer) {
        this.tracer = tracer;
    }

    @KafkaListener(id = "traced", topics = "traced-events", groupId = "traced")
    void on(String payload) {
        traceIds.add(tracer.currentSpan().context().traceId());
    }

    public List<String> traceIds() {
        return traceIds;
    }
}
