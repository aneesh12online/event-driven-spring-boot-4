package com.tripdesk.ch16;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Test;

class BookingTest {

    private final BookingEvent requested =
            new BookingEvent.Requested("b1", "Mia", 500);

    @Test
    void payingARequestedBookingRecordsThePayment() {
        var state = Booking.replay(List.of(requested));           // given

        var events = state.decide(new BookingCommand.Pay("b1", 500)); // when

        assertThat(events).containsExactly(new BookingEvent.Paid("b1", 500)); // then
    }

    @Test
    void aCancelledBookingCannotBePaid() {
        var state = Booking.replay(List.of(requested,
                new BookingEvent.Cancelled("b1", "changed plans")));

        assertThatThrownBy(() -> state.decide(new BookingCommand.Pay("b1", 500)))
                .hasMessage("nothing to pay");
    }

    @Test
    void payingTwiceChangesNothing() {
        var state = Booking.replay(List.of(requested,
                new BookingEvent.Paid("b1", 500)));

        assertThat(state.decide(new BookingCommand.Pay("b1", 500))).isEmpty();
    }
}
