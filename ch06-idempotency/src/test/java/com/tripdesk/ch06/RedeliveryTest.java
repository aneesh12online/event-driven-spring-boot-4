package com.tripdesk.ch06;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.tripdesk.common.Event;
import com.tripdesk.common.Json;
import com.tripdesk.test.KafkaTestConfig;
import com.tripdesk.test.PostgresTestConfig;
import com.tripdesk.test.Topics;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.kafka.autoconfigure.KafkaConnectionDetails;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.core.KafkaTemplate;

@SpringBootTest
@Import({PostgresTestConfig.class, KafkaTestConfig.class})
class RedeliveryTest {

    @Autowired KafkaTemplate<String, String> kafka;
    @Autowired KafkaConnectionDetails connection;
    @Autowired JdbcClient jdbc;
    @Autowired IdempotentRequests requests;

    @Test
    void duplicateMessageHasOneEffect() {
        UUID booking = UUID.randomUUID();
        String json = stay(booking, 2);

        kafka.send("stay-requests", booking.toString(), json);
        kafka.send("stay-requests", booking.toString(), json);
        // a marker behind the duplicate tells us both were processed
        UUID marker = UUID.randomUUID();
        kafka.send("stay-requests", booking.toString(), stay(marker, 1));

        await().until(() -> reservations(marker) == 1);
        assertThat(reservations(booking)).isEqualTo(1);
    }

    @Test
    void poisonMessageGoesToTheDeadLetterTopic() {
        UUID booking = UUID.randomUUID();

        kafka.send("stay-requests", booking.toString(), stay(booking, 0));

        await().untilAsserted(() -> assertThat(
                Topics.drain(connection, "stay-requests-dlt"))
                .anyMatch(v -> v.contains(booking.toString())));
    }

    @Test
    void sameIdempotencyKeyRunsTheActionOnce() {
        AtomicInteger runs = new AtomicInteger();

        String first = requests.execute("k-1", () -> "booking-" + runs.incrementAndGet());
        String second = requests.execute("k-1", () -> "booking-" + runs.incrementAndGet());

        assertThat(second).isEqualTo(first);
        assertThat(runs).hasValue(1);
    }

    private String stay(UUID booking, int nights) {
        return Json.write(Event.of("stay.requested", booking.toString(),
                new HotelConsumer.StayRequested(booking, nights)));
    }

    private long reservations(UUID booking) {
        return jdbc.sql("select count(*) from hotel_reservation where booking_id = ?")
                .param(booking).query(Long.class).single();
    }
}
