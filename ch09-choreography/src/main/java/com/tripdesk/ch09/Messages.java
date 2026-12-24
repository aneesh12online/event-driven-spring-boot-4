package com.tripdesk.ch09;

import java.util.UUID;

/** Every event carries the data the next step needs. */
public record Messages(UUID bookingId, String traveller, String city,
                       long amountCents, String reason) {

    public Messages because(String why) {
        return new Messages(bookingId, traveller, city, amountCents, why);
    }
}
