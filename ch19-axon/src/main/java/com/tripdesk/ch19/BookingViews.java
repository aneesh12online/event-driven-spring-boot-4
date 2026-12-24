package com.tripdesk.ch19;

import com.tripdesk.ch19.Messages.BookingPaid;
import com.tripdesk.ch19.Messages.BookingRequested;
import com.tripdesk.ch19.Messages.BookingView;
import com.tripdesk.ch19.Messages.FindBooking;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.axonframework.messaging.eventhandling.annotation.EventHandler;
import org.axonframework.messaging.queryhandling.annotation.QueryHandler;
import org.springframework.stereotype.Component;

/** A projection. In memory to keep the example short. */
@Component
public class BookingViews {

    private final Map<String, BookingView> views = new ConcurrentHashMap<>();

    @EventHandler
    void on(BookingRequested e) {
        views.put(e.bookingId(),
                new BookingView(e.bookingId(), e.traveller(), "REQUESTED"));
    }

    @EventHandler
    void on(BookingPaid e) {
        views.computeIfPresent(e.bookingId(),
                (id, view) -> new BookingView(id, view.traveller(), "PAID"));
    }

    @QueryHandler
    BookingView find(FindBooking query) {
        return views.get(query.bookingId());
    }
}
