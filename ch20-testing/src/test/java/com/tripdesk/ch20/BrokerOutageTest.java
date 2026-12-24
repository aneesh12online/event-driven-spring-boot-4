package com.tripdesk.ch20;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.tripdesk.ch04.Application;
import com.tripdesk.ch04.BookingService;
import com.tripdesk.test.KafkaTestConfig;
import com.tripdesk.test.PostgresTestConfig;
import com.tripdesk.test.Topics;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.kafka.autoconfigure.KafkaConnectionDetails;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.testcontainers.kafka.KafkaContainer;

/** Fault injection: freeze the broker and check that nothing is lost. */
@SpringBootTest(classes = Application.class)
@Import({PostgresTestConfig.class, KafkaTestConfig.class})
class BrokerOutageTest {

    @Autowired BookingService bookings;
    @Autowired JdbcClient jdbc;
    @Autowired KafkaContainer broker;
    @Autowired KafkaConnectionDetails kafka;

    @Test
    void bookingsSurviveAFrozenBroker() {
        UUID id;
        broker.getDockerClient().pauseContainerCmd(broker.getContainerId()).exec();
        try {
            // the customer is still served while Kafka is frozen
            id = bookings.book("Mia", 42_000);
            await().during(Duration.ofSeconds(3))
                    .until(() -> unpublished(id) == 1);
        } finally {
            broker.getDockerClient().unpauseContainerCmd(broker.getContainerId()).exec();
        }

        await().atMost(Duration.ofSeconds(60)).until(() -> unpublished(id) == 0);
        assertThat(Topics.drain(kafka, "booking-events"))
                .anyMatch(json -> json.contains(id.toString()));
    }

    private long unpublished(UUID bookingId) {
        return jdbc.sql("""
                select count(*) from outbox
                where msg_key = ? and published_at is null""")
                .param(bookingId.toString()).query(Long.class).single();
    }
}
