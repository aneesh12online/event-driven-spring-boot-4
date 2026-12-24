package com.tripdesk.ch10;

import com.tripdesk.common.Event;
import com.tripdesk.common.Json;
import com.tripdesk.messaging.Inbox;
import com.tripdesk.messaging.Outbox;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class Orchestrator {

    private final SagaRepository sagas;
    private final Outbox outbox;
    private final Inbox inbox;
    private final Duration stepTimeout;

    Orchestrator(SagaRepository sagas, Outbox outbox, Inbox inbox,
                 @Value("${saga.step-timeout:30s}") Duration stepTimeout) {
        this.sagas = sagas;
        this.outbox = outbox;
        this.inbox = inbox;
        this.stepTimeout = stepTimeout;
    }

    @Transactional
    public UUID start(long amountCents) {
        var saga = new SagaInstance(UUID.randomUUID(), SagaState.RESERVING_FLIGHT,
                amountCents, 0, deadline(), 0);
        sagas.insert(saga);
        send(saga, "flight.reserve");
        return saga.id();
    }

    @Transactional
    @KafkaListener(id = "orchestrator", groupId = "orchestrator",
            topics = "saga-replies")
    void onReply(String payload) {
        Event event = Json.readEvent(payload);
        if (inbox.firstDelivery("orchestrator", event.id())) {
            apply(event.dataAs(Reply.class));
        }
    }

    /** State change and next command commit together, or not at all. */
    @Transactional
    public void apply(Reply reply) {
        SagaInstance saga = sagas.find(reply.sagaId()).orElseThrow();
        // a reply that does not fit the current state is stale: ignore it
        Transitions.on(saga.state(), reply).ifPresent(step -> {
            int attempts = step.next() == saga.state() ? saga.attempts() + 1 : 0;
            var updated = new SagaInstance(saga.id(), step.next(),
                    saga.amountCents(), attempts, deadline(), saga.version());
            sagas.update(updated);
            step.actions().forEach(action -> send(updated, action));
        });
    }

    /** Operator action: send the current step's command again. */
    @Transactional
    public void retry(UUID id) {
        SagaInstance saga = sagas.find(id).orElseThrow();
        if (saga.state().finished()) {
            return;
        }
        sagas.update(new SagaInstance(saga.id(), saga.state(),
                saga.amountCents(), 0, deadline(), saga.version()));
        send(saga, commandFor(saga.state()));
    }

    private static String commandFor(SagaState state) {
        return switch (state) {
            case RESERVING_FLIGHT -> "flight.reserve";
            case RESERVING_HOTEL -> "hotel.reserve";
            case CHARGING_CARD -> "payment.charge";
            case CANCELLING_HOTEL -> "hotel.cancel";
            case CANCELLING_FLIGHT -> "flight.cancel";
            case COMPLETED, ABORTED -> throw new IllegalStateException();
        };
    }

    private void send(SagaInstance saga, String action) {
        var command = new Command(saga.id(), action, saga.amountCents());
        outbox.append(command.participant() + "-commands",
                Event.of(action, saga.id().toString(), command));
    }

    private Instant deadline() {
        return Instant.now().plus(stepTimeout);
    }
}
