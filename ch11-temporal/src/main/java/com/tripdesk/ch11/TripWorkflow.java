package com.tripdesk.ch11;

import io.temporal.workflow.WorkflowInterface;
import io.temporal.workflow.WorkflowMethod;

@WorkflowInterface
public interface TripWorkflow {

    @WorkflowMethod
    String book(String bookingId, long amountCents);
}
