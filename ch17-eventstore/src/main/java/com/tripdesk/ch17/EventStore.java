package com.tripdesk.ch17;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;

public class EventStore {

    private final JdbcClient jdbc;

    public EventStore(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Appends only if the stream is still at expectedVersion (0 = new). */
    @Transactional
    public void append(String streamId, int expectedVersion, List<NewEvent> events) {
        // one writer at a time, so global_seq order equals commit order
        jdbc.sql("select pg_advisory_xact_lock(4712)").query().listOfRows();

        int version = expectedVersion;
        for (NewEvent event : events) {
            if (version != currentVersion(streamId)) {
                throw new ConcurrentAppendException(streamId, expectedVersion);
            }
            try {
                jdbc.sql("""
                        insert into events (stream_id, version, type, schema, data)
                        values (?, ?, ?, ?, ?::jsonb)""")
                        .params(streamId, ++version, event.type(), event.schema(),
                                event.data())
                        .update();
            } catch (DuplicateKeyException e) {
                throw new ConcurrentAppendException(streamId, expectedVersion);
            }
        }
    }

    public int currentVersion(String streamId) {
        return jdbc.sql("select coalesce(max(version), 0) from events where stream_id = ?")
                .param(streamId).query(Integer.class).single();
    }

    public List<StoredEvent> load(String streamId, int afterVersion) {
        return jdbc.sql("""
                select * from events where stream_id = ? and version > ?
                order by version""")
                .params(streamId, afterVersion)
                .query(EventStore::map).list();
    }

    public List<StoredEvent> readAll(long afterSeq, int limit) {
        return jdbc.sql("select * from events where global_seq > ? order by global_seq limit ?")
                .params(afterSeq, limit)
                .query(EventStore::map).list();
    }

    private static StoredEvent map(ResultSet rs, int row) throws SQLException {
        return new StoredEvent(rs.getLong("global_seq"), rs.getString("stream_id"),
                rs.getInt("version"), rs.getString("type"), rs.getInt("schema"),
                rs.getString("data"));
    }
}
