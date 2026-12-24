package com.tripdesk.ch11;

import io.temporal.activity.ActivityInterface;

@ActivityInterface
public interface TripActivities {

    void reserveFlight(String bookingId);

    void cancelFlight(String bookingId);

    void reserveHotel(String bookingId);

    void cancelHotel(String bookingId);

    void chargeCard(String bookingId, long amountCents);
}
