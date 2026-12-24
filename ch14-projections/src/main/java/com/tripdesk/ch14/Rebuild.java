package com.tripdesk.ch14;

import com.tripdesk.common.Json;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.apache.kafka.common.TopicPartition;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/** Builds a fresh copy of the view beside the live one, then swaps them. */
@Component
public class Rebuild {

    private final ConsumerFactory<String, String> consumers;
    private final TripProjection projection;
    private final JdbcClient jdbc;
    private final TransactionTemplate tx;

    Rebuild(ConsumerFactory<String, String> consumers, TripProjection projection,
            JdbcClient jdbc, TransactionTemplate tx) {
        this.consumers = consumers;
        this.projection = projection;
        this.jdbc = jdbc;
        this.tx = tx;
    }

    public void run() {
        jdbc.sql("drop table if exists trip_view_next").update();
        jdbc.sql("create table trip_view_next (like trip_view including all)").update();

        try (var consumer = consumers.createConsumer("rebuild-" + UUID.randomUUID(), "")) {
            List<TopicPartition> partitions = consumer.partitionsFor("trip-events")
                    .stream()
                    .map(p -> new TopicPartition(p.topic(), p.partition()))
                    .toList();
            consumer.assign(partitions);
            consumer.seekToBeginning(partitions);
            Map<TopicPartition, Long> end = consumer.endOffsets(partitions);

            while (partitions.stream().anyMatch(p -> consumer.position(p) < end.get(p))) {
                consumer.poll(Duration.ofMillis(500)).forEach(record ->
                        projection.apply("trip_view_next",
                                Json.readEvent(record.value()).dataAs(TripEvent.class)));
            }
        }
        // events published after "end" reach the live table only: see chapter 14
        tx.executeWithoutResult(s -> {
            jdbc.sql("alter table trip_view rename to trip_view_old").update();
            jdbc.sql("alter table trip_view_next rename to trip_view").update();
            jdbc.sql("drop table trip_view_old").update();
        });
    }
}
