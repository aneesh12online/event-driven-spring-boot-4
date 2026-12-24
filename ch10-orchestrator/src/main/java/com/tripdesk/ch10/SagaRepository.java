package com.tripdesk.ch10;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class SagaRepository {

    private final JdbcClient jdbc;

    SagaRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public void insert(SagaInstance saga) {
        jdbc.sql("insert into saga values (?, ?, ?, ?, ?, 0)")
                .params(saga.id(), saga.state().name(), saga.amountCents(),
                        saga.attempts(), Timestamp.from(saga.deadline()))
                .update();
    }

    public Optional<SagaInstance> find(UUID id) {
        return jdbc.sql("select * from saga where id = ?")
                .param(id).query(SagaRepository::map).optional();
    }

    /** Saves only if nobody else changed the row since it was read. */
    public void update(SagaInstance saga) {
        int rows = jdbc.sql("""
                update saga set state = ?, attempts = ?, deadline = ?,
                    version = version + 1
                where id = ? and version = ?""")
                .params(saga.state().name(), saga.attempts(),
                        Timestamp.from(saga.deadline()), saga.id(), saga.version())
                .update();
        if (rows == 0) {
            throw new OptimisticLockingFailureException("saga " + saga.id());
        }
    }

    public List<SagaInstance> overdue(Instant now) {
        return jdbc.sql("""
                select * from saga
                where deadline < ? and state not in ('COMPLETED', 'ABORTED')
                order by deadline limit 100""")
                .param(Timestamp.from(now))
                .query(SagaRepository::map).list();
    }

    private static SagaInstance map(ResultSet rs, int row) throws SQLException {
        return new SagaInstance(rs.getObject("id", UUID.class),
                SagaState.valueOf(rs.getString("state")),
                rs.getLong("amount_cents"), rs.getInt("attempts"),
                rs.getTimestamp("deadline").toInstant(), rs.getInt("version"));
    }
}
