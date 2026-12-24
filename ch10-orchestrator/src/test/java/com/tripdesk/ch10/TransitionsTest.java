package com.tripdesk.ch10;

import static com.tripdesk.ch10.SagaState.*;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class TransitionsTest {

    @Test
    void declinedCardStartsCompensatingTheHotel() {
        var step = Transitions.on(CHARGING_CARD, reply("payment", Reply.Outcome.FAILED));

        assertThat(step).hasValueSatisfying(s -> {
            assertThat(s.next()).isEqualTo(CANCELLING_HOTEL);
            assertThat(s.actions()).containsExactly("hotel.cancel");
        });
    }

    @Test
    void lateReplyIsIgnored() {
        assertThat(Transitions.on(CHARGING_CARD, reply("flight", Reply.Outcome.OK)))
                .isEmpty();
        assertThat(Transitions.on(ABORTED, reply("hotel", Reply.Outcome.OK)))
                .isEmpty();
    }

    @Test
    void unknownChargeIsAskedAgain() {
        var step = Transitions.on(CHARGING_CARD,
                reply("payment", Reply.Outcome.TIMED_OUT));

        assertThat(step).hasValueSatisfying(
                s -> assertThat(s.next()).isEqualTo(CHARGING_CARD));
    }

    private Reply reply(String step, Reply.Outcome outcome) {
        return new Reply(UUID.randomUUID(), step, outcome);
    }
}
