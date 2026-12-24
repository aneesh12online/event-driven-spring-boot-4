package com.tripdesk.ch11;

import io.temporal.activity.ActivityOptions;
import io.temporal.common.RetryOptions;
import io.temporal.failure.ActivityFailure;
import io.temporal.spring.boot.WorkflowImpl;
import io.temporal.workflow.Saga;
import io.temporal.workflow.Workflow;
import java.time.Duration;

@WorkflowImpl(taskQueues = "trips")
public class TripWorkflowImpl implements TripWorkflow {

    private final TripActivities activities = Workflow.newActivityStub(
            TripActivities.class,
            ActivityOptions.newBuilder()
                    .setStartToCloseTimeout(Duration.ofSeconds(10))
                    .setRetryOptions(RetryOptions.newBuilder()
                            .setMaximumAttempts(3)
                            .setDoNotRetry("CardDeclined")
                            .build())
                    .build());

    @Override
    public String book(String bookingId, long amountCents) {
        Saga saga = new Saga(new Saga.Options.Builder()
                .setParallelCompensation(false)
                .build());
        try {
            // register the compensation first: a timed-out call may have worked
            saga.addCompensation(activities::cancelFlight, bookingId);
            activities.reserveFlight(bookingId);

            saga.addCompensation(activities::cancelHotel, bookingId);
            activities.reserveHotel(bookingId);

            activities.chargeCard(bookingId, amountCents);
            return "CONFIRMED";
        } catch (ActivityFailure e) {
            saga.compensate();
            return "REJECTED";
        }
    }
}
