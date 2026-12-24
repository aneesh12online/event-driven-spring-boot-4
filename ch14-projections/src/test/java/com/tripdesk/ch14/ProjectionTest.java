package com.tripdesk.ch14;

import static org.assertj.core.api.Assertions.assertThat;

import com.tripdesk.common.Event;
import com.tripdesk.common.Json;
import com.tripdesk.test.KafkaTestConfig;
import com.tripdesk.test.PostgresTestConfig;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.core.KafkaTemplate;

@SpringBootTest
@Import({PostgresTestConfig.class, KafkaTestConfig.class})
class ProjectionTest {

    @Autowired KafkaTemplate<String, String> kafka;
    @Autowired TripReader reader;
    @Autowired Rebuild rebuild;
    @Autowired JdbcClient jdbc;

    @Test
    void staleRedeliveryDoesNotOverwriteNewerState() {
        UUID id = UUID.randomUUID();
        publish(id, 1, "PENDING");
        publish(id, 2, "CONFIRMED");
        publish(id, 1, "PENDING"); // the old event arrives again
        UUID marker = UUID.randomUUID();
        publish(marker, 1, "PENDING");

        reader.await(marker, 1, Duration.ofSeconds(30)).orElseThrow();

        var trip = reader.await(id, 2, Duration.ofSeconds(30)).orElseThrow();
        assertThat(trip.status()).isEqualTo("CONFIRMED");
    }

    @Test
    void viewCanBeRebuiltFromTheTopic() {
        UUID id = UUID.randomUUID();
        publish(id, 1, "CONFIRMED");
        reader.await(id, 1, Duration.ofSeconds(30)).orElseThrow();
        jdbc.sql("update trip_view set status = 'CORRUPT'").update();

        rebuild.run();

        assertThat(reader.find(id).orElseThrow().status()).isEqualTo("CONFIRMED");
    }

    private void publish(UUID id, long version, String status) {
        var data = new TripEvent(id, version, "Mia", "Porto", status);
        var event = Event.of("trip.changed", id.toString(), data);
        kafka.send("trip-events", id.toString(), Json.write(event)).join();
    }
}
