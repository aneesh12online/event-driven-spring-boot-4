package com.tripdesk.ch21;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Component;

/** The number that tells you the pipeline is falling behind. */
@Component
public class BacklogMetrics {

    private final AtomicLong oldestSeconds = new AtomicLong();

    BacklogMetrics(MeterRegistry registry) {
        Gauge.builder("outbox.oldest.unpublished.seconds", oldestSeconds, AtomicLong::get)
                .description("Age of the oldest unpublished outbox row")
                .register(registry);
    }

    /** Refreshed by a scheduled query in a real service. */
    public void record(long seconds) {
        oldestSeconds.set(seconds);
    }
}
