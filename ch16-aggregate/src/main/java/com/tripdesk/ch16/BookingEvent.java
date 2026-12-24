package com.tripdesk.ch16;

/** Facts, named in the past tense. */
public sealed interface BookingEvent {

    record Requested(String bookingId, String traveller, long amountCents)
            implements BookingEvent {
    }

    record Paid(String bookingId, long amountCents) implements BookingEvent {
    }

    record Cancelled(String bookingId, String reason) implements BookingEvent {
    }
}
