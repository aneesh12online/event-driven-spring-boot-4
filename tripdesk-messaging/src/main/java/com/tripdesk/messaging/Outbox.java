package com.tripdesk.messaging;

import com.tripdesk.common.Event;
import com.tripdesk.common.Json;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Stores a message in the same transaction as the business change. */
public class Outbox {

    private final JdbcClient jdbc;

    public Outbox(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void append(String topic, Event event) {
        jdbc.sql("""
                insert into outbox (id, topic, msg_key, payload)
                values (?, ?, ?, ?)""")
                .params(event.id(), topic, event.aggregateId(), Json.write(event))
                .update();
    }
}
