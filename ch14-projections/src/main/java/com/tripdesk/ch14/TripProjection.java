package com.tripdesk.ch14;

import com.tripdesk.common.Json;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class TripProjection {

    private final JdbcClient jdbc;

    TripProjection(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional
    @KafkaListener(id = "trip-view", groupId = "trip-view", topics = "trip-events")
    public void on(String payload) {
        apply("trip_view", Json.readEvent(payload).dataAs(TripEvent.class));
    }

    /** The version check makes duplicates and stale redeliveries harmless. */
    void apply(String table, TripEvent e) {
        jdbc.sql("""
                insert into %s (booking_id, traveller, city, status, version)
                values (?, ?, ?, ?, ?)
                on conflict (booking_id) do update
                    set status = excluded.status, city = excluded.city,
                        version = excluded.version
                    where %s.version < excluded.version""".formatted(table, table))
                .params(e.bookingId(), e.traveller(), e.city(), e.status(), e.version())
                .update();
    }
}
