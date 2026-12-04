package io.sourceripple.notify.application.webhook;

import static org.assertj.core.api.Assertions.assertThat;

import io.sourceripple.demo.application.receiver.DemoSignatureVerifier;
import io.sourceripple.shared.infrastructure.config.SourceRippleProperties;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class WebhookSignerTest {

    private static final String SECRET = "whsec-known-vector-secret-0123456789";
    private static final byte[] BODY = "{\"eventId\":\"evt_1\",\"type\":\"ping\"}".getBytes(StandardCharsets.UTF_8);
    private final WebhookSigner signer = new WebhookSigner();

    @Test
    void knownVectorGivesTheSameSignature() {
        assertThat(signer.sign(SECRET, "1794900000", BODY))
                .isEqualTo("v1=cdb62dfb83d95cc0f8d88a3d08df173279cbd011919990ad0ee180309f1501fb");
        assertThat(signer.sign(SECRET, "1794900001", BODY)).isNotEqualTo(signer.sign(SECRET, "1794900000", BODY));
    }

    @Test
    void demoReceiverAcceptsWhatTheSignerProduces() {
        var properties = new SourceRippleProperties(null, null, null, null, null, null, null, null, null, null, null,
                new SourceRippleProperties.Demo(true, SECRET, null));
        var verifier = new DemoSignatureVerifier(properties,
                Clock.fixed(Instant.ofEpochSecond(1_794_900_030L), ZoneOffset.UTC));

        assertThat(verifier.verify("1794900000", signer.sign(SECRET, "1794900000", BODY), BODY))
                .isEqualTo(DemoSignatureVerifier.Result.VALID);
    }
}
