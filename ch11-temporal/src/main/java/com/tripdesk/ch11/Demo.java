package com.tripdesk.ch11;

import io.temporal.client.WorkflowClient;
import io.temporal.client.WorkflowOptions;
import java.util.UUID;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Starts two bookings against a real server: run with the "demo" profile. */
@Component
@Profile("demo")
class Demo implements CommandLineRunner {

    private final WorkflowClient client;

    Demo(WorkflowClient client) {
        this.client = client;
    }

    @Override
    public void run(String... args) {
        // workers start after runners finish, so wait for results off this thread
        new Thread(this::bookTwice).start();
    }

    private void bookTwice() {
        for (long amountCents : new long[] {120_000, 900_000}) {
            var workflow = client.newWorkflowStub(TripWorkflow.class,
                    WorkflowOptions.newBuilder()
                            .setTaskQueue("trips")
                            .setWorkflowId("trip-" + UUID.randomUUID())
                            .build());
            System.out.println(amountCents + " cents -> "
                    + workflow.book("demo", amountCents));
        }
    }
}
