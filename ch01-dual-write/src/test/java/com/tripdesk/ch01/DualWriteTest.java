package com.tripdesk.ch01;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tripdesk.test.KafkaTestConfig;
import com.tripdesk.test.PostgresTestConfig;
import com.tripdesk.test.Topics;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.kafka.autoconfigure.KafkaConnectionDetails;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

@SpringBootTest
@Import({PostgresTestConfig.class, KafkaTestConfig.class})
class DualWriteTest {

    @Autowired NaiveBookingService bookings;
    @Autowired JdbcClient jdbc;
    @Autowired KafkaConnectionDetails kafka;

    @Test
    void crashLeavesAnEventForABookingThatDoesNotExist() {
        assertThatThrownBy(() -> bookings.book("Mia", true))
                .hasMessageContaining("power cut");

        long rows = jdbc.sql("select count(*) from booking")
                .query(Long.class).single();
        assertThat(rows).isZero();
        assertThat(Topics.drain(kafka, "bookings")).contains("booked:Mia");
    }
}
