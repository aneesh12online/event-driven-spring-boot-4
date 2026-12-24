package com.tripdesk.ch16;

/** Requests, which may be refused. */
public sealed interface BookingCommand {

    record Request(String bookingId, String traveller, long amountCents)
            implements BookingCommand {
    }

    record Pay(String bookingId, long amountCents) implements BookingCommand {
    }

    record Cancel(String bookingId, String reason) implements BookingCommand {
    }
}
