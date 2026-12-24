package com.tripdesk.ch10;

import static com.tripdesk.ch10.SagaState.*;

import java.util.List;
import java.util.Optional;

/** The whole saga in one pure function: no database, no Kafka. */
public final class Transitions {

    public record Step(SagaState next, List<String> actions) {
    }

    public static Optional<Step> on(SagaState state, Reply reply) {
        boolean ok = reply.outcome() == Reply.Outcome.OK;
        boolean unknown = reply.outcome() == Reply.Outcome.TIMED_OUT;

        return Optional.ofNullable(switch (state) {
            case RESERVING_FLIGHT -> !reply.step().equals("flight") ? null
                    : ok ? step(RESERVING_HOTEL, "hotel.reserve")
                    // on timeout the reservation may exist, so cancel it anyway
                    : unknown ? step(CANCELLING_FLIGHT, "flight.cancel")
                    : step(ABORTED);
            case RESERVING_HOTEL -> !reply.step().equals("hotel") ? null
                    : ok ? step(CHARGING_CARD, "payment.charge")
                    : unknown ? step(CANCELLING_HOTEL, "hotel.cancel")
                    : step(CANCELLING_FLIGHT, "flight.cancel");
            // the charge is the pivot: once it succeeds there is no way back
            case CHARGING_CARD -> !reply.step().equals("payment") ? null
                    : ok ? step(COMPLETED)
                    // an unknown charge is asked for again, never guessed
                    : unknown ? step(CHARGING_CARD, "payment.charge")
                    : step(CANCELLING_HOTEL, "hotel.cancel");
            // compensations are retried until they succeed
            case CANCELLING_HOTEL -> !reply.step().equals("hotel") ? null
                    : ok ? step(CANCELLING_FLIGHT, "flight.cancel")
                    : step(CANCELLING_HOTEL, "hotel.cancel");
            case CANCELLING_FLIGHT -> !reply.step().equals("flight") ? null
                    : ok ? step(ABORTED)
                    : step(CANCELLING_FLIGHT, "flight.cancel");
            case COMPLETED, ABORTED -> null;
        });
    }

    private static Step step(SagaState next, String... actions) {
        return new Step(next, List.of(actions));
    }

    private Transitions() {
    }
}
