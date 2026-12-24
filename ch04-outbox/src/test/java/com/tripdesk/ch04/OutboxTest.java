package com.tripdesk.ch04;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;

import com.tripdesk.test.KafkaTestConfig;
import com.tripdesk.test.PostgresTestConfig;
import com.tripdesk.test.Topics;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.kafka.autoconfigure.KafkaConnectionDetails;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest
@Import({PostgresTestConfig.class, KafkaTestConfig.class})
class OutboxTest {

    @Autowired BookingService bookings;
    @Autowired JdbcClient jdbc;
    @Autowired TransactionTemplate tx;
    @Autowired KafkaConnectionDetails kafka;

    @Test
    void committedBookingIsPublished() {
        UUID id = bookings.book("Mia", 42_000);

        await().untilAsserted(() -> assertThat(unpublished()).isZero());
        assertThat(Topics.drain(kafka, "booking-events"))
                .anyMatch(json -> json.contains(id.toString()));
    }

    @Test
    void rolledBackBookingLeavesNothingBehind() {
        assertThatThrownBy(() -> tx.executeWithoutResult(s -> {
            bookings.book("Noor", 10_000);
            throw new IllegalStateException("crash before commit");
        })).hasMessageContaining("crash");

        assertThat(count("booking where traveller = 'Noor'")).isZero();
        assertThat(count("outbox where payload like '%Noor%'")).isZero();
    }

    private long unpublished() {
        return count("outbox where published_at is null");
    }

    private long count(String from) {
        return jdbc.sql("select count(*) from " + from).query(Long.class).single();
    }
}
