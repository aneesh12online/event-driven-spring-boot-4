package com.tripdesk.ch11;

import static org.assertj.core.api.Assertions.assertThat;

import io.temporal.client.WorkflowClient;
import io.temporal.client.WorkflowOptions;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

// an in-memory Temporal server, no Docker needed
@SpringBootTest(properties = "spring.temporal.test-server.enabled=true")
class TripWorkflowTest {

    @Autowired WorkflowClient client;
    @Autowired TripActivitiesImpl activities;

    @Test
    void confirmsAGoodBooking() {
        assertThat(run("b-1", 120_000)).isEqualTo("CONFIRMED");
        assertThat(calls("b-1"))
                .containsExactly("reserveFlight", "reserveHotel", "chargeCard");
    }

    @Test
    void compensatesWhenTheCardIsDeclined() {
        assertThat(run("b-2", 900_000)).isEqualTo("REJECTED");
        assertThat(calls("b-2")).containsExactly("reserveFlight", "reserveHotel",
                "chargeCard", "cancelHotel", "cancelFlight");
    }

    private String run(String id, long amountCents) {
        var workflow = client.newWorkflowStub(TripWorkflow.class,
                WorkflowOptions.newBuilder()
                        .setTaskQueue("trips")
                        .setWorkflowId("trip-" + id)
                        .build());
        return workflow.book(id, amountCents);
    }

    private List<String> calls(String bookingId) {
        return activities.calls().stream()
                .filter(c -> c.startsWith(bookingId + " "))
                .map(c -> c.substring(bookingId.length() + 1))
                .toList();
    }
}
