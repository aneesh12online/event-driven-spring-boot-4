package com.tripdesk.messaging;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.support.TransactionTemplate;

/** Polls the outbox and publishes unsent rows, oldest first. */
public class OutboxRelay {

    private record Row(long seq, String topic, String key, String payload) {
    }

    private final JdbcClient jdbc;
    private final KafkaTemplate<String, String> kafka;
    private final TransactionTemplate tx;

    public OutboxRelay(JdbcClient jdbc, KafkaTemplate<String, String> kafka,
                       TransactionTemplate tx) {
        this.jdbc = jdbc;
        this.kafka = kafka;
        this.tx = tx;
    }

    @Scheduled(fixedDelayString = "${outbox.poll-ms:200}")
    public void publishPending() {
        tx.executeWithoutResult(status -> {
            // only one relay instance works at a time, which preserves order
            boolean leader = jdbc.sql("select pg_try_advisory_xact_lock(4711)")
                    .query(Boolean.class).single();
            if (leader) {
                pending().forEach(this::publish);
            }
        });
    }

    private List<Row> pending() {
        return jdbc.sql("""
                select seq, topic, msg_key, payload from outbox
                where published_at is null order by seq limit 100""")
                .query((rs, n) -> new Row(rs.getLong("seq"), rs.getString("topic"),
                        rs.getString("msg_key"), rs.getString("payload")))
                .list();
    }

    private void publish(Row row) {
        try {
            // wait for the broker's acknowledgement before marking the row
            kafka.send(row.topic(), row.key(), row.payload())
                    .get(10, TimeUnit.SECONDS);
        } catch (Exception e) {
            // rolls back; the whole batch is retried on the next poll
            throw new IllegalStateException("publish failed for row " + row.seq(), e);
        }
        jdbc.sql("update outbox set published_at = now() where seq = ?")
                .param(row.seq())
                .update();
    }
}
