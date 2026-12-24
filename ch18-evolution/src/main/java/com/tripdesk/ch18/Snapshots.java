package com.tripdesk.ch18;

import com.tripdesk.ch16.Booking;
import com.tripdesk.ch17.BookingEvents;
import com.tripdesk.ch17.EventStore;
import com.tripdesk.ch17.StoredEvent;
import com.tripdesk.common.Json;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;

/** A snapshot is a cache of the fold. Deleting it must be harmless. */
public class Snapshots {

    static final int SHAPE = 1;  // bump when the state class changes
    static final int EVERY = 50;

    public record Loaded(Booking state, int version, int eventsReplayed) {
    }

    private record Saved(int version, String data) {
    }

    private final EventStore store;
    private final JdbcClient jdbc;

    public Snapshots(EventStore store, JdbcClient jdbc) {
        this.store = store;
        this.jdbc = jdbc;
    }

    public Loaded load(String streamId) {
        Optional<Saved> saved = jdbc.sql("""
                select version, data from snapshot where stream_id = ? and shape = ?""")
                .params(streamId, SHAPE)
                .query((rs, n) -> new Saved(rs.getInt(1), rs.getString(2)))
                .optional();

        Booking state = saved.map(s -> Json.MAPPER.readValue(s.data(), Booking.class))
                .orElse(Booking.EMPTY);
        int version = saved.map(Saved::version).orElse(0);

        List<StoredEvent> tail = store.load(streamId, version);
        for (StoredEvent event : tail) {
            state = state.evolve(BookingEvents.fromStored(event));
            version = event.version();
        }
        if (tail.size() >= EVERY) {
            save(streamId, version, state);
        }
        return new Loaded(state, version, tail.size());
    }

    private void save(String streamId, int version, Booking state) {
        jdbc.sql("""
                insert into snapshot values (?, ?, ?, ?::jsonb)
                on conflict (stream_id) do update
                set version = excluded.version, shape = excluded.shape,
                    data = excluded.data""")
                .params(streamId, version, SHAPE, Json.write(state))
                .update();
    }
}
