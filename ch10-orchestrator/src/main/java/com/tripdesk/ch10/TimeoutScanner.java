package com.tripdesk.ch10;

import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Turns silence into an input the state machine can handle. */
@Component
class TimeoutScanner {

    static final int MAX_ATTEMPTS = 5;
    private static final Logger log = LoggerFactory.getLogger(TimeoutScanner.class);

    private final SagaRepository sagas;
    private final Orchestrator orchestrator;

    TimeoutScanner(SagaRepository sagas, Orchestrator orchestrator) {
        this.sagas = sagas;
        this.orchestrator = orchestrator;
    }

    @Scheduled(fixedDelayString = "${saga.scan-ms:1000}")
    void scan() {
        for (SagaInstance saga : sagas.overdue(Instant.now())) {
            if (saga.attempts() >= MAX_ATTEMPTS) {
                log.error("saga {} is stuck in {}, needs a person",
                        saga.id(), saga.state());
                continue;
            }
            try {
                orchestrator.apply(new Reply(saga.id(), waitingFor(saga.state()),
                        Reply.Outcome.TIMED_OUT));
            } catch (OptimisticLockingFailureException e) {
                log.debug("a real reply won the race for saga {}", saga.id());
            }
        }
    }

    static String waitingFor(SagaState state) {
        return switch (state) {
            case RESERVING_FLIGHT, CANCELLING_FLIGHT -> "flight";
            case RESERVING_HOTEL, CANCELLING_HOTEL -> "hotel";
            case CHARGING_CARD -> "payment";
            case COMPLETED, ABORTED -> throw new IllegalStateException();
        };
    }
}
