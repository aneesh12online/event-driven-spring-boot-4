package com.tripdesk.ch09;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.tripdesk.test.KafkaTestConfig;
import com.tripdesk.test.PostgresTestConfig;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

@SpringBootTest
@Import({PostgresTestConfig.class, KafkaTestConfig.class})
class ChoreographyTest {

    @Autowired BookingService bookings;
    @Autowired JdbcClient jdbc;

    @Test
    void happyPathConfirmsTheBooking() {
        UUID id = bookings.request("Mia", "Lisbon", 120_000);

        awaitStatus(id, "CONFIRMED");
        assertThat(statusIn("flight_seat", id)).isEqualTo("HELD");
        assertThat(statusIn("hotel_room", id)).isEqualTo("HELD");
    }

    @Test
    void declinedCardReleasesHotelAndFlight() {
        UUID id = bookings.request("Noor", "Lisbon", 900_000);

        awaitStatus(id, "REJECTED");
        assertThat(statusIn("flight_seat", id)).isEqualTo("RELEASED");
        assertThat(statusIn("hotel_room", id)).isEqualTo("RELEASED");
    }

    @Test
    void fullHotelReleasesOnlyTheFlight() {
        UUID id = bookings.request("Kai", "Atlantis", 120_000);

        awaitStatus(id, "REJECTED");
        assertThat(statusIn("flight_seat", id)).isEqualTo("RELEASED");
    }

    private void awaitStatus(UUID id, String status) {
        await().atMost(Duration.ofSeconds(30))
                .untilAsserted(() -> assertThat(bookings.status(id)).isEqualTo(status));
    }

    private String statusIn(String table, UUID id) {
        return jdbc.sql("select status from " + table + " where booking_id = ?")
                .param(id).query(String.class).single();
    }
}
