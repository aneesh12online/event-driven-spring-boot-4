package com.tripdesk.ch07.booking;

import java.util.UUID;
import org.springframework.modulith.events.Externalized;

/** Delivered to local listeners and also published to Kafka. */
@Externalized("booking-confirmed::#{#this.bookingId().toString()}")
public record BookingConfirmed(UUID bookingId, String traveller) {
}
