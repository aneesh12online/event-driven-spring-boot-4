package com.tripdesk.ch17;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tripdesk.ch16.BookingCommand;
import com.tripdesk.test.PostgresTestConfig;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest
@Import(PostgresTestConfig.class)
class EventStoreTest {

    @Autowired EventStore store;
    @Autowired BookingHandler bookings;
    @Autowired Subscription subscription;

    @Test
    void commandsBecomeAStreamOfEvents() {
        bookings.handle("b1", new BookingCommand.Request("b1", "Mia", 500));
        bookings.handle("b1", new BookingCommand.Pay("b1", 500));

        assertThat(store.load("booking-b1", 0)).extracting(StoredEvent::type)
                .containsExactly("booking-requested", "booking-paid");
    }

    @Test
    void staleWriterIsRejected() {
        var event = new NewEvent("note", 1, "{}");
        store.append("s1", 0, List.of(event));

        assertThatThrownBy(() -> store.append("s1", 0, List.of(event)))
                .isInstanceOf(ConcurrentAppendException.class);
    }

    @Test
    void onlyOneOfTenRacingWritersWins() throws Exception {
        var event = new NewEvent("note", 1, "{}");
        List<Callable<Boolean>> writers = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            writers.add(() -> {
                try {
                    store.append("race", 0, List.of(event));
                    return true;
                } catch (ConcurrentAppendException e) {
                    return false;
                }
            });
        }
        try (var pool = Executors.newVirtualThreadPerTaskExecutor()) {
            long wins = pool.invokeAll(writers).stream()
                    .filter(f -> f.resultNow()).count();
            assertThat(wins).isEqualTo(1);
        }
    }

    @Test
    void subscriptionSeesEachEventOnce() {
        store.append("s2", 0, List.of(new NewEvent("note", 1, "{}")));
        List<Long> seen = new ArrayList<>();

        while (subscription.poll("audit", e -> seen.add(e.globalSeq())) > 0) {
            // drain
        }
        subscription.poll("audit", e -> seen.add(e.globalSeq()));

        assertThat(seen).doesNotHaveDuplicates().isSorted().isNotEmpty();
    }
}
