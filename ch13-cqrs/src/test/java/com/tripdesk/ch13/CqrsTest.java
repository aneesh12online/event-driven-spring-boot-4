package com.tripdesk.ch13;

import static org.assertj.core.api.Assertions.assertThat;

import com.tripdesk.test.PostgresTestConfig;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest
@Import(PostgresTestConfig.class)
class CqrsTest {

    @Autowired BookingCommands commands;
    @Autowired TripQueries queries;
    @Autowired TripComposer composer;

    @Test
    void queriesSeeTheCommandsInTheirOwnShape() {
        commands.place(new BookingCommands.PlaceBooking("Mia", "Porto", 100));
        var second = commands.place(
                new BookingCommands.PlaceBooking("Noor", "Porto", 200));
        commands.cancel(second);

        assertThat(queries.revenueByCity())
                .contains(new TripQueries.CitySummary("Porto", 1, 100));
    }

    @Test
    void slowServiceDoesNotSinkThePage() {
        var trip = composer.compose(() -> "LH123", () -> {
            sleep(2000);
            return "Hotel Central";
        }, Duration.ofMillis(200));

        assertThat(trip).isEqualTo(new TripComposer.Trip("LH123", "unavailable"));
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
