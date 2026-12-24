package com.tripdesk.ch14;

import java.util.UUID;

/** version counts the changes to one booking: 1, 2, 3 ... */
public record TripEvent(UUID bookingId, long version, String traveller,
                        String city, String status) {
}
