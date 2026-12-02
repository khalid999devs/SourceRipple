package io.sourceripple.monitor.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.Random;
import org.junit.jupiter.api.Test;

class BackoffPolicyTest {

    private static final Instant NOW = Instant.parse("2026-11-29T07:42:00Z");

    private final BackoffPolicy backoff = new BackoffPolicy(new Random(17));

    @Test
    void appliesEachStepWithJitterAndCapsTheDelay() {
        long[] steps = {900, 3600, 14400, 43200, 86400};
        for (int n = 0; n < steps.length; n++) {
            long value = steps[n];
            assertThat(backoff.retryAt(NOW, n + 1, null))
                    .isBetween(NOW.plusSeconds(value * 9 / 10), NOW.plusSeconds(Math.min(86400, value * 11 / 10)));
        }
        assertThat(backoff.retryAt(NOW, 14, null)).isBeforeOrEqualTo(NOW.plusSeconds(86400));
        assertThat(backoff.nextCheckAt(NOW, 3600)).isBetween(NOW.plusSeconds(3240), NOW.plusSeconds(3960));
    }

    @Test
    void honorsLongerRetryAfterAndIgnoresMalformedValues() {
        assertThat(backoff.retryAt(NOW, 1, "1200")).isEqualTo(NOW.plusSeconds(1200));
        assertThat(backoff.retryAt(NOW, 1, "Sun, 29 Nov 2026 08:12:00 GMT")).isEqualTo(NOW.plusSeconds(1800));
        assertThat(backoff.retryAt(NOW, 1, "later")).isBetween(NOW.plusSeconds(810), NOW.plusSeconds(990));
    }
}
