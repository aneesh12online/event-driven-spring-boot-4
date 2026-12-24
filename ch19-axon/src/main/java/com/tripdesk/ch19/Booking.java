package com.tripdesk.ch19;

import com.tripdesk.ch19.Messages.BookingPaid;
import com.tripdesk.ch19.Messages.BookingRequested;
import com.tripdesk.ch19.Messages.PayBooking;
import com.tripdesk.ch19.Messages.RequestBooking;
import org.axonframework.eventsourcing.annotation.EventSourcingHandler;
import org.axonframework.eventsourcing.annotation.reflection.EntityCreator;
import org.axonframework.extension.spring.stereotype.EventSourced;
import org.axonframework.messaging.commandhandling.annotation.CommandHandler;
import org.axonframework.messaging.eventhandling.gateway.EventAppender;

@EventSourced(tagKey = "Booking", idType = String.class)
public class Booking {

    private boolean requested;
    private boolean paid;
    private long amountCents;

    @EntityCreator
    public Booking() {
    }

    // static: runs when no booking with this id has any events yet
    @CommandHandler
    static void handle(RequestBooking command, EventAppender events) {
        events.append(new BookingRequested(command.bookingId(), command.traveller(),
                command.amountCents()));
    }

    @CommandHandler
    void handle(RequestBooking command) {
        throw new IllegalStateException("booking already exists");
    }

    @CommandHandler
    void handle(PayBooking command, EventAppender events) {
        if (!requested || paid) {
            throw new IllegalStateException("nothing to pay");
        }
        if (command.amountCents() != amountCents) {
            throw new IllegalStateException("wrong amount");
        }
        events.append(new BookingPaid(command.bookingId(), command.amountCents()));
    }

    @EventSourcingHandler
    void on(BookingRequested event) {
        requested = true;
        amountCents = event.amountCents();
    }

    @EventSourcingHandler
    void on(BookingPaid event) {
        paid = true;
    }
}
