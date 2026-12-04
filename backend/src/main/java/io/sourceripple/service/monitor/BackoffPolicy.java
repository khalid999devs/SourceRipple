package io.sourceripple.service.monitor;

import java.time.Duration;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.concurrent.ThreadLocalRandom;
import java.util.random.RandomGenerator;

public class BackoffPolicy {

    private static final long[] BACKOFF_SECONDS = {900, 3600, 14400, 43200, 86400};
    private final RandomGenerator random;

    public BackoffPolicy() {
        this(ThreadLocalRandom.current());
    }

    public BackoffPolicy(RandomGenerator random) {
        this.random = random;
    }

    public Instant retryAt(Instant now, int failures, String retryAfter) {
        long delay = BACKOFF_SECONDS[Math.min(failures, BACKOFF_SECONDS.length) - 1];
        long seconds = Math.min(BACKOFF_SECONDS[BACKOFF_SECONDS.length - 1], jitter(delay));
        Instant backoff = now.plusSeconds(seconds);
        Instant requested = retryAfter(now, retryAfter);
        return requested != null && requested.isAfter(backoff) ? requested : backoff;
    }

    public Instant nextCheckAt(Instant now, long intervalSeconds) {
        return now.plusSeconds(jitter(intervalSeconds));
    }

    private long jitter(long seconds) {
        long spread = seconds / 10;
        return seconds + random.nextLong(-spread, spread + 1);
    }

    private static Instant retryAfter(Instant now, String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        try {
            return now.plus(Duration.ofSeconds(Math.clamp(Long.parseLong(value.trim()), 0, 86400)));
        } catch (NumberFormatException ignored) {
            try {
                Instant date = ZonedDateTime.parse(value.trim(), DateTimeFormatter.RFC_1123_DATE_TIME).toInstant();
                Instant maximum = now.plusSeconds(86400);
                return date.isAfter(maximum) ? maximum : date;
            } catch (DateTimeParseException malformed) {
                return null;
            }
        }
    }
}
