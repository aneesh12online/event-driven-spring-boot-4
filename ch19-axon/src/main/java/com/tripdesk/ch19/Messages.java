package com.tripdesk.ch19;

import org.axonframework.eventsourcing.annotation.EventTag;
import org.axonframework.modelling.annotation.TargetEntityId;

public final class Messages {

    public record RequestBooking(@TargetEntityId String bookingId, String traveller,
                                 long amountCents) {
    }

    public record PayBooking(@TargetEntityId String bookingId, long amountCents) {
    }

    public record BookingRequested(@EventTag(key = "Booking") String bookingId,
                                   String traveller, long amountCents) {
    }

    public record BookingPaid(@EventTag(key = "Booking") String bookingId,
                              long amountCents) {
    }

    public record FindBooking(String bookingId) {
    }

    public record BookingView(String bookingId, String traveller, String status) {
    }

    private Messages() {
    }
}
