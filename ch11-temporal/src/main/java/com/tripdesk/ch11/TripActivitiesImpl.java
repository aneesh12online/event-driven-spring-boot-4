package com.tripdesk.ch11;

import io.temporal.failure.ApplicationFailure;
import io.temporal.spring.boot.ActivityImpl;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.stereotype.Component;

@Component
@ActivityImpl(taskQueues = "trips")
public class TripActivitiesImpl implements TripActivities {

    private final List<String> calls = new CopyOnWriteArrayList<>();

    @Override
    public void reserveFlight(String bookingId) {
        calls.add(bookingId + " reserveFlight");
    }

    @Override
    public void cancelFlight(String bookingId) {
        calls.add(bookingId + " cancelFlight");
    }

    @Override
    public void reserveHotel(String bookingId) {
        calls.add(bookingId + " reserveHotel");
    }

    @Override
    public void cancelHotel(String bookingId) {
        calls.add(bookingId + " cancelHotel");
    }

    @Override
    public void chargeCard(String bookingId, long amountCents) {
        calls.add(bookingId + " chargeCard");
        if (amountCents > 500_000) {
            throw ApplicationFailure.newFailure("card declined", "CardDeclined");
        }
    }

    public List<String> calls() {
        return calls;
    }
}
