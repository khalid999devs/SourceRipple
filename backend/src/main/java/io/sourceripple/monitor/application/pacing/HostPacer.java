package io.sourceripple.monitor.application.pacing;

import io.sourceripple.shared.infrastructure.config.SourceRippleProperties;
import java.net.URI;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class HostPacer {

    private final Map<String, Instant> nextByHost = new HashMap<>();
    private final Clock clock;
    private final Duration gap;

    public HostPacer(Clock clock, SourceRippleProperties properties) {
        this.clock = clock;
        this.gap = properties.fetch().perHostGap();
    }

    public synchronized Optional<Instant> reserve(String url) {
        String host = URI.create(url).getHost();
        Instant now = clock.instant();
        nextByHost.values().removeIf(next -> !next.isAfter(now));
        Instant availableAt = nextByHost.get(host);
        if (availableAt != null) {
            return Optional.of(availableAt);
        }
        nextByHost.put(host, now.plus(gap));
        return Optional.empty();
    }
}
