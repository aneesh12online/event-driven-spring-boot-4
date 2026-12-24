package com.tripdesk.ch01;

import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Deliberately broken: writes to two systems with no shared transaction. */
@Service
public class NaiveBookingService {

    private final JdbcClient jdbc;
    private final KafkaTemplate<String, String> kafka;

    NaiveBookingService(JdbcClient jdbc, KafkaTemplate<String, String> kafka) {
        this.jdbc = jdbc;
        this.kafka = kafka;
    }

    @Transactional
    public String book(String traveller, boolean crashBeforeCommit) {
        String id = UUID.randomUUID().toString();
        jdbc.sql("insert into booking(id, traveller) values (?, ?)")
                .params(id, traveller)
                .update();

        kafka.send("bookings", id, "booked:" + traveller).join();

        if (crashBeforeCommit) {
            throw new IllegalStateException("power cut before commit");
        }
        return id;
    }
}
