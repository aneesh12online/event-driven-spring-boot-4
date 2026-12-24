package com.tripdesk.ch07;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.tripdesk.ch07.booking.BookingManagement;
import com.tripdesk.ch07.notification.Mailer;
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
import org.springframework.modulith.core.ApplicationModules;
import org.springframework.modulith.events.IncompleteEventPublications;

@SpringBootTest
@Import({PostgresTestConfig.class, KafkaTestConfig.class})
class ModulithTest {

    @Autowired BookingManagement bookings;
    @Autowired Mailer mailer;
    @Autowired JdbcClient jdbc;
    @Autowired KafkaConnectionDetails kafka;
    @Autowired IncompleteEventPublications incomplete;

    @Test
    void modulesRespectTheirBoundaries() {
        ApplicationModules.of(Application.class).verify();
    }

    @Test
    void eventReachesTheListenerAndKafka() {
        UUID id = bookings.confirm("Mia");

        await().untilAsserted(() -> assertThat(mailer.sent()).contains("Mia"));
        assertThat(Topics.drain(kafka, "booking-confirmed"))
                .anyMatch(json -> json.contains(id.toString()));
    }

    @Test
    void failedListenerIsKeptAndRetried() {
        mailer.setDown(true);
        bookings.confirm("Noor");
        await().untilAsserted(() -> assertThat(openPublications()).isPositive());

        mailer.setDown(false);
        await().pollDelay(Duration.ofSeconds(1)).untilAsserted(() -> {
            incomplete.resubmitIncompletePublications(publication -> true);
            assertThat(mailer.sent()).contains("Noor");
        });
    }

    private long openPublications() {
        return jdbc.sql("""
                select count(*) from event_publication where completion_date is null""")
                .query(Long.class).single();
    }
}
