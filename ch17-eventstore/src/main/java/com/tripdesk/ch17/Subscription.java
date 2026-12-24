package com.tripdesk.ch17;

import java.util.List;
import java.util.function.Consumer;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

/** Feeds new events to a handler and remembers how far it got. */
public class Subscription {

    private final EventStore store;
    private final JdbcClient jdbc;
    private final TransactionTemplate tx;

    public Subscription(EventStore store, JdbcClient jdbc, TransactionTemplate tx) {
        this.store = store;
        this.jdbc = jdbc;
        this.tx = tx;
    }

    /** Handler writes and checkpoint move commit together. */
    public int poll(String subscriber, Consumer<StoredEvent> handler) {
        return tx.execute(status -> {
            jdbc.sql("insert into checkpoint values (?, 0) on conflict do nothing")
                    .param(subscriber).update();
            long position = jdbc.sql("""
                    select position from checkpoint where subscriber = ? for update""")
                    .param(subscriber).query(Long.class).single();
            List<StoredEvent> batch = store.readAll(position, 500);
            batch.forEach(handler);
            if (!batch.isEmpty()) {
                jdbc.sql("update checkpoint set position = ? where subscriber = ?")
                        .params(batch.getLast().globalSeq(), subscriber).update();
            }
            return batch.size();
        });
    }
}
