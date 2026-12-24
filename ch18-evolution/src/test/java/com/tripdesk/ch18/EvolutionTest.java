package com.tripdesk.ch18;

import static org.assertj.core.api.Assertions.assertThat;

import com.tripdesk.ch16.Booking;
import com.tripdesk.ch16.BookingEvent;
import com.tripdesk.ch17.BookingEvents;
import com.tripdesk.ch17.EventStore;
import com.tripdesk.ch17.NewEvent;
import com.tripdesk.ch17.StoredEvent;
import com.tripdesk.test.PostgresTestConfig;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest
@Import(PostgresTestConfig.class)
class EvolutionTest {

    @Autowired EventStore store;
    @Autowired Snapshots snapshots;
    @Autowired CryptoShredder shredder;

    @Test
    void oldEventIsReadInTheNewShape() {
        var v1 = new StoredEvent(1, "booking-b1", 1, "booking-requested", 1,
                "{\"bookingId\":\"b1\",\"traveller\":\"Mia\",\"amountCents\":5}");

        var v2 = Upcasters.upcast(v1);

        assertThat(v2.schema()).isEqualTo(2);
        assertThat(v2.data()).contains("\"currency\":\"EUR\"");
    }

    @Test
    void snapshotShortensTheReplay() {
        List<NewEvent> events = new ArrayList<>();
        events.add(BookingEvents.toStored(new BookingEvent.Requested("b9", "Mia", 5)));
        for (int i = 0; i < 59; i++) {
            events.add(BookingEvents.toStored(new BookingEvent.Paid("b9", 5)));
        }
        store.append("booking-b9", 0, events);

        var first = snapshots.load("booking-b9");
        var second = snapshots.load("booking-b9");

        assertThat(first.eventsReplayed()).isEqualTo(60);
        assertThat(second.eventsReplayed()).isZero();
        assertThat(second.state().status()).isEqualTo(Booking.Status.PAID);
    }

    @Test
    void forgettingAPersonMakesTheirDataUnreadable() {
        String stored = shredder.encrypt("traveller-7", "mia@example.com");
        assertThat(shredder.decrypt("traveller-7", stored)).contains("mia@example.com");

        shredder.forget("traveller-7");

        assertThat(shredder.decrypt("traveller-7", stored)).isEmpty();
    }
}
