package com.tripdesk.ch10;

import com.tripdesk.common.Event;
import com.tripdesk.common.Json;
import com.tripdesk.messaging.Inbox;
import com.tripdesk.messaging.Outbox;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Stand-ins for the flight, hotel and payment services, with faults on demand. */
@Component
public class Participants {

    public static final long CARD_LIMIT_CENTS = 500_000;

    private final Inbox inbox;
    private final Outbox outbox;
    private final Set<String> silent = ConcurrentHashMap.newKeySet();
    private final List<String> received = new CopyOnWriteArrayList<>();

    Participants(Inbox inbox, Outbox outbox) {
        this.inbox = inbox;
        this.outbox = outbox;
    }

    @Transactional
    @KafkaListener(id = "participants", groupId = "participants",
            topics = {"flight-commands", "hotel-commands", "payment-commands"})
    void on(String payload) {
        Event event = Json.readEvent(payload);
        if (!inbox.firstDelivery("participants", event.id())) {
            return;
        }
        Command command = event.dataAs(Command.class);
        received.add(command.sagaId() + " " + command.action());
        if (silent.contains(command.action())) {
            return; // the service is down or the reply is lost
        }
        boolean declined = command.action().equals("payment.charge")
                && command.amountCents() > CARD_LIMIT_CENTS;
        var reply = new Reply(command.sagaId(), command.participant(),
                declined ? Reply.Outcome.FAILED : Reply.Outcome.OK);
        outbox.append("saga-replies",
                Event.of("saga.reply", command.sagaId().toString(), reply));
    }

    public void silence(String action) {
        silent.add(action);
    }

    public void restore() {
        silent.clear();
    }

    public List<String> received() {
        return received;
    }
}
