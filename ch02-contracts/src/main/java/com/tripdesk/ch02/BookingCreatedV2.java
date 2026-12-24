package com.tripdesk.ch02;

/** V2 adds a currency. Old events have none, so the reader supplies one. */
public record BookingCreatedV2(
        String bookingId, String traveller, long amountCents, String currency) {

    public BookingCreatedV2 {
        if (currency == null) {
            currency = "EUR";
        }
    }
}
