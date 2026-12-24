package com.tripdesk.ch21;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.tripdesk.test.KafkaTestConfig;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.tracing.Tracer;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.KafkaTemplate;

@SpringBootTest
@Import(KafkaTestConfig.class)
class TracingTest {

    @Autowired Tracer tracer;
    @Autowired TraceCarrier carrier;
    @Autowired Listener listener;
    @Autowired BacklogMetrics backlog;
    @Autowired MeterRegistry registry;
    @Autowired KafkaTemplate<String, String> kafka;

    @Test
    void theTraceSurvivesTheOutbox() {
        // the request thread: capture the headers as if writing an outbox row
        var request = tracer.nextSpan().name("POST /bookings").start();
        Map<String, String> headers;
        try (var scope = tracer.withSpan(request)) {
            headers = carrier.capture();
        } finally {
            request.end();
        }

        // later, the relay thread
        carrier.resume(headers, () -> kafka.send("traced-events", "k", "v").join());

        await().untilAsserted(() -> assertThat(listener.traceIds())
                .contains(request.context().traceId()));
    }

    @Test
    void backlogAgeIsAMetric() {
        backlog.record(42);

        assertThat(registry.get("outbox.oldest.unpublished.seconds").gauge().value())
                .isEqualTo(42);
    }
}
