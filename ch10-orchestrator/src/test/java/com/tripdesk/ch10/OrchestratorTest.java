package com.tripdesk.ch10;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.tripdesk.test.KafkaTestConfig;
import com.tripdesk.test.PostgresTestConfig;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest(properties = {"saga.step-timeout=3s", "saga.scan-ms=200"})
@Import({PostgresTestConfig.class, KafkaTestConfig.class})
class OrchestratorTest {

    @Autowired Orchestrator orchestrator;
    @Autowired SagaRepository sagas;
    @Autowired Participants participants;

    @AfterEach
    void heal() {
        participants.restore();
    }

    @Test
    void completesWhenEveryStepSucceeds() {
        UUID id = orchestrator.start(120_000);

        awaitState(id, SagaState.COMPLETED);
    }

    @Test
    void compensatesInReverseOrderWhenTheCardIsDeclined() {
        UUID id = orchestrator.start(900_000);

        awaitState(id, SagaState.ABORTED);
        assertThat(commands(id)).containsExactly("flight.reserve", "hotel.reserve",
                "payment.charge", "hotel.cancel", "flight.cancel");
    }

    @Test
    void silentHotelTimesOutAndIsCancelled() {
        participants.silence("hotel.reserve");

        UUID id = orchestrator.start(120_000);

        awaitState(id, SagaState.ABORTED);
        assertThat(commands(id)).containsExactly("flight.reserve", "hotel.reserve",
                "hotel.cancel", "flight.cancel");
    }

    private List<String> commands(UUID id) {
        return participants.received().stream()
                .filter(line -> line.startsWith(id.toString()))
                .map(line -> line.substring(line.indexOf(' ') + 1))
                .toList();
    }

    private void awaitState(UUID id, SagaState state) {
        await().atMost(Duration.ofSeconds(40)).untilAsserted(() -> assertThat(
                sagas.find(id).orElseThrow().state()).isEqualTo(state));
    }
}
