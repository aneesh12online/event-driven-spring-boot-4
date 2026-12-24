package com.tripdesk.ch10;

import java.time.Instant;
import java.util.UUID;

public record SagaInstance(UUID id, SagaState state, long amountCents,
                           int attempts, Instant deadline, int version) {
}
