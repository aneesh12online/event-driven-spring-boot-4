package com.tripdesk.ch19;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;

import com.tripdesk.ch19.Messages.BookingView;
import com.tripdesk.ch19.Messages.FindBooking;
import com.tripdesk.ch19.Messages.PayBooking;
import com.tripdesk.ch19.Messages.RequestBooking;
import com.tripdesk.test.PostgresTestConfig;
import org.axonframework.messaging.commandhandling.gateway.CommandGateway;
import org.axonframework.messaging.queryhandling.gateway.QueryGateway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest
@Import(PostgresTestConfig.class)
class AxonBookingTest {

    @Autowired CommandGateway commands;
    @Autowired QueryGateway queries;
    @Autowired JdbcTemplate jdbc;

    @Test
    void commandsUpdateTheQueryModel() {
        commands.sendAndWait(new RequestBooking("a1", "Mia", 500));
        commands.sendAndWait(new PayBooking("a1", 500));

        await().untilAsserted(() -> assertThat(
                queries.query(new FindBooking("a1"), BookingView.class).join())
                .extracting(BookingView::status).isEqualTo("PAID"));
    }

    @Test
    void eventsAreStoredInPostgres() {
        commands.sendAndWait(new RequestBooking("a4", "Lee", 500));

        assertThat(jdbc.queryForObject("""
                select count(*) from aggregate_event_entry
                where aggregate_identifier = 'a4'""", Long.class)).isEqualTo(1);
    }

    @Test
    void theSameBookingCannotBeRequestedTwice() {
        commands.sendAndWait(new RequestBooking("a3", "Kai", 500));

        assertThatThrownBy(() ->
                commands.sendAndWait(new RequestBooking("a3", "Kai", 500)))
                .hasStackTraceContaining("already exists");
    }

    @Test
    void theRulesComeFromReplayedEvents() {
        commands.sendAndWait(new RequestBooking("a2", "Noor", 500));
        commands.sendAndWait(new PayBooking("a2", 500));

        assertThatThrownBy(() -> commands.sendAndWait(new PayBooking("a2", 500)))
                .hasStackTraceContaining("nothing to pay");
    }
}
