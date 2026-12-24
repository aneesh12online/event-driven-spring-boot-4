package com.tripdesk.ch13;

import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Write side: enforces rules, returns no query data. */
@Service
public class BookingCommands {

    public record PlaceBooking(String traveller, String city, long amountCents) {
    }

    private final JdbcClient jdbc;

    BookingCommands(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional
    public UUID place(PlaceBooking command) {
        if (command.amountCents() <= 0) {
            throw new IllegalArgumentException("amount must be positive");
        }
        UUID id = UUID.randomUUID();
        jdbc.sql("insert into booking values (?, ?, ?, ?, 'PENDING')")
                .params(id, command.traveller(), command.city(), command.amountCents())
                .update();
        return id;
    }

    @Transactional
    public void cancel(UUID id) {
        int rows = jdbc.sql("""
                update booking set status = 'CANCELLED'
                where id = ? and status <> 'CANCELLED'""")
                .param(id).update();
        if (rows == 0) {
            throw new IllegalStateException("not found or already cancelled");
        }
    }
}
