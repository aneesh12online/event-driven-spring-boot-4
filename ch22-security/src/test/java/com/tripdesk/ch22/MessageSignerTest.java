package com.tripdesk.ch22;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class MessageSignerTest {

    private final MessageSigner signer = new MessageSigner(
            "a-test-secret-of-32-bytes-or-more".getBytes(StandardCharsets.UTF_8));

    @Test
    void acceptsAnUntouchedMessage() {
        String signature = signer.sign("payments", "b1", "{\"amount\":5}");

        assertThat(signer.verify("payments", "b1", "{\"amount\":5}", signature)).isTrue();
    }

    @Test
    void rejectsChangedContentAndReplayOnAnotherTopic() {
        String signature = signer.sign("payments", "b1", "{\"amount\":5}");

        assertThat(signer.verify("payments", "b1", "{\"amount\":9}", signature)).isFalse();
        assertThat(signer.verify("refunds", "b1", "{\"amount\":5}", signature)).isFalse();
    }
}
