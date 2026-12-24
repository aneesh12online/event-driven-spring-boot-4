package com.tripdesk.ch17;

import com.tripdesk.ch16.Booking;
import com.tripdesk.ch16.BookingCommand;
import com.tripdesk.ch16.BookingEvent;
import java.util.List;

/** Load, decide, append. The same three steps for every command. */
public class BookingHandler {

    private final EventStore store;

    public BookingHandler(EventStore store) {
        this.store = store;
    }

    public List<BookingEvent> handle(String bookingId, BookingCommand command) {
        String stream = "booking-" + bookingId;
        List<StoredEvent> history = store.load(stream, 0);
        Booking state = Booking.replay(
                history.stream().map(BookingEvents::fromStored).toList());

        List<BookingEvent> events = state.decide(command);
        if (!events.isEmpty()) {
            int version = history.isEmpty() ? 0 : history.getLast().version();
            store.append(stream, version,
                    events.stream().map(BookingEvents::toStored).toList());
        }
        return events;
    }
}
