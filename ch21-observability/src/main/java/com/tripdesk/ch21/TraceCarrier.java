package com.tripdesk.ch21;

import io.micrometer.tracing.Span;
import io.micrometer.tracing.Tracer;
import io.micrometer.tracing.propagation.Propagator;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import org.springframework.stereotype.Component;

/**
 * An outbox breaks a trace: another thread publishes later. Store the trace
 * headers with the row, and restore them when publishing.
 */
@Component
public class TraceCarrier {

    private final Tracer tracer;
    private final Propagator propagator;

    TraceCarrier(Tracer tracer, Propagator propagator) {
        this.tracer = tracer;
        this.propagator = propagator;
    }

    /** Call while writing the outbox row. */
    public Map<String, String> capture() {
        Map<String, String> headers = new HashMap<>();
        var context = tracer.currentTraceContext().context();
        if (context != null) {
            propagator.inject(context, headers, Map::put);
        }
        return headers;
    }

    /** Call while publishing it. */
    public <T> T resume(Map<String, String> headers, Supplier<T> action) {
        Span span = propagator.extract(headers, Map::get).name("outbox.publish").start();
        try (var scope = tracer.withSpan(span)) {
            return action.get();
        } finally {
            span.end();
        }
    }
}
