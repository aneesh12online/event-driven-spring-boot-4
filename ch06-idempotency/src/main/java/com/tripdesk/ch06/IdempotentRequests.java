package com.tripdesk.ch06;

import java.util.function.Supplier;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Idempotency keys for synchronous APIs: same key, same answer, one effect. */
@Component
public class IdempotentRequests {

    private final JdbcClient jdbc;

    IdempotentRequests(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional
    public String execute(String key, Supplier<String> action) {
        // a concurrent request with the same key blocks here until we commit
        boolean first = jdbc.sql("""
                insert into idempotency_key values (?, '') on conflict do nothing""")
                .param(key).update() == 1;
        if (!first) {
            return jdbc.sql("select response from idempotency_key where key = ?")
                    .param(key).query(String.class).single();
        }
        String response = action.get();
        jdbc.sql("update idempotency_key set response = ? where key = ?")
                .params(response, key).update();
        return response;
    }
}
