package com.tripdesk.ch14;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component
public class TripReader {

    public record Trip(UUID bookingId, String traveller, String city,
                       String status, long version) {
    }

    private final JdbcClient jdbc;

    TripReader(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Waits, briefly, until the view has caught up to the wanted version. */
    public Optional<Trip> await(UUID id, long minVersion, Duration limit) {
        long end = System.nanoTime() + limit.toNanos();
        while (true) {
            Optional<Trip> trip = find(id).filter(t -> t.version() >= minVersion);
            if (trip.isPresent() || System.nanoTime() > end) {
                return trip;
            }
            try {
                Thread.sleep(50); // cheap on a virtual thread
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return Optional.empty();
            }
        }
    }

    public Optional<Trip> find(UUID id) {
        return jdbc.sql("select * from trip_view where booking_id = ?")
                .param(id)
                .query((rs, n) -> new Trip(id, rs.getString("traveller"),
                        rs.getString("city"), rs.getString("status"),
                        rs.getLong("version")))
                .optional();
    }
}
