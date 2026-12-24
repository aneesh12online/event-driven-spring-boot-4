package com.tripdesk.ch17;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootApplication
public class Application {

    @Bean
    EventStore eventStore(JdbcClient jdbc) {
        return new EventStore(jdbc);
    }

    @Bean
    BookingHandler bookingHandler(EventStore store) {
        return new BookingHandler(store);
    }

    @Bean
    Subscription subscription(EventStore store, JdbcClient jdbc, TransactionTemplate tx) {
        return new Subscription(store, jdbc, tx);
    }

    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }
}
