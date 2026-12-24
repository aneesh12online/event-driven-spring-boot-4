package com.tripdesk.ch18;

import com.tripdesk.ch17.EventStore;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.simple.JdbcClient;

@SpringBootApplication
public class Application {

    @Bean
    EventStore eventStore(JdbcClient jdbc) {
        return new EventStore(jdbc);
    }

    @Bean
    Snapshots snapshots(EventStore store, JdbcClient jdbc) {
        return new Snapshots(store, jdbc);
    }

    @Bean
    CryptoShredder cryptoShredder(JdbcClient jdbc) {
        return new CryptoShredder(jdbc);
    }

    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }
}
