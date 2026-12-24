package com.tripdesk.ch16;

import com.tripdesk.ch16.BookingCommand.Cancel;
import com.tripdesk.ch16.BookingCommand.Pay;
import com.tripdesk.ch16.BookingCommand.Request;
import java.util.List;

/** State is a fold over events. Nothing here touches a database. */
public record Booking(Status status, long amountCents) {

    public enum Status { NONE, REQUESTED, PAID, CANCELLED }

    public static final Booking EMPTY = new Booking(Status.NONE, 0);

    /** Which events does this command produce, given the current state? */
    public List<BookingEvent> decide(BookingCommand command) {
        return switch (command) {
            case Request r -> {
                require(status == Status.NONE, "booking already exists");
                require(r.amountCents() > 0, "amount must be positive");
                yield List.of(new BookingEvent.Requested(
                        r.bookingId(), r.traveller(), r.amountCents()));
            }
            case Pay p -> {
                if (status == Status.PAID) {
                    yield List.of(); // already done: idempotent
                }
                require(status == Status.REQUESTED, "nothing to pay");
                require(p.amountCents() == amountCents, "wrong amount");
                yield List.of(new BookingEvent.Paid(p.bookingId(), p.amountCents()));
            }
            case Cancel c -> {
                require(status != Status.NONE, "no such booking");
                if (status == Status.CANCELLED) {
                    yield List.of();
                }
                yield List.of(new BookingEvent.Cancelled(c.bookingId(), c.reason()));
            }
        };
    }

    /** Applies one fact. It never refuses: the event already happened. */
    public Booking evolve(BookingEvent event) {
        return switch (event) {
            case BookingEvent.Requested r ->
                    new Booking(Status.REQUESTED, r.amountCents());
            case BookingEvent.Paid p -> new Booking(Status.PAID, amountCents);
            case BookingEvent.Cancelled c -> new Booking(Status.CANCELLED, amountCents);
        };
    }

    public static Booking replay(Iterable<? extends BookingEvent> history) {
        Booking state = EMPTY;
        for (BookingEvent event : history) {
            state = state.evolve(event);
        }
        return state;
    }

    private static void require(boolean rule, String message) {
        if (!rule) {
            throw new IllegalStateException(message);
        }
    }
}
