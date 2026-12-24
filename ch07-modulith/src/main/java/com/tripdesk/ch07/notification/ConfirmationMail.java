package com.tripdesk.ch07.notification;

import com.tripdesk.ch07.booking.BookingConfirmed;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

@Component
class ConfirmationMail {

    private final Mailer mailer;

    ConfirmationMail(Mailer mailer) {
        this.mailer = mailer;
    }

    // async, after commit, in its own transaction, and tracked until it succeeds
    @ApplicationModuleListener
    void on(BookingConfirmed event) {
        mailer.send(event.traveller());
    }
}
