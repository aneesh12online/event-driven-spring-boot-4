package com.tripdesk.messaging;

import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Remembers which messages a consumer has already handled. */
public class Inbox {

    private final JdbcClient jdbc;

    public Inbox(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Returns false when this consumer has seen the message before. */
    @Transactional(propagation = Propagation.MANDATORY)
    public boolean firstDelivery(String consumer, UUID messageId) {
        return jdbc.sql("""
                insert into inbox (consumer, message_id) values (?, ?)
                on conflict do nothing""")
                .params(consumer, messageId)
                .update() == 1;
    }
}
