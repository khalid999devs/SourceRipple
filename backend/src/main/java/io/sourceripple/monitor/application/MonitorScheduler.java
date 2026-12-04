package io.sourceripple.monitor.application;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import io.sourceripple.diff.application.ChangeDetectionService;
import io.sourceripple.monitor.domain.model.MonitorRun;
import io.sourceripple.monitor.domain.model.RunTrigger;
import io.sourceripple.monitor.domain.repository.MonitorRunRepository;
import io.sourceripple.shared.api.ErrorCode;
import io.sourceripple.shared.api.error.status.NotFoundException;
import io.sourceripple.shared.api.error.status.RateLimitedException;
import io.sourceripple.shared.infrastructure.SourceRippleMetrics;
import io.sourceripple.shared.infrastructure.config.SourceRippleProperties;
import io.sourceripple.source.domain.model.Source;
import io.sourceripple.source.domain.model.WatchStatus;
import io.sourceripple.source.domain.repository.SourceRepository;
import io.sourceripple.source.domain.repository.WatchRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class MonitorScheduler {

    private static final Duration MANUAL_WINDOW = Duration.ofMinutes(1);

    private final SourceRepository sources;
    private final WatchRepository watches;
    private final MonitorRunRepository runs;
    private final ChangeDetectionService changes;
    private final Clock clock;
    private final Duration lease;
    private final int batch;
    private final SourceRippleMetrics metrics;

    MonitorScheduler(SourceRepository sources, MonitorRunRepository runs, ChangeDetectionService changes,
            Clock clock, SourceRippleProperties properties) {
        this(sources, null, runs, changes, clock, properties, new SourceRippleMetrics(new SimpleMeterRegistry()));
    }

    @Autowired
    MonitorScheduler(SourceRepository sources, WatchRepository watches, MonitorRunRepository runs,
            ChangeDetectionService changes, Clock clock, SourceRippleProperties properties,
            SourceRippleMetrics metrics) {
        this.sources = sources;
        this.watches = watches;
        this.runs = runs;
        this.changes = changes;
        this.clock = clock;
        this.lease = properties.scheduler().lease();
        this.batch = properties.scheduler().claimBatch();
        this.metrics = metrics;
    }

    @Transactional(readOnly = true)
    public void refreshGauges() {
        metrics.setSourcesDue(sources.countDue(clock.instant()));
        metrics.setSourcesFailing(sources.countByLastErrorCodeIsNotNull());
        if (watches != null) {
            metrics.setWatchesActive(watches.countByStatus(WatchStatus.ACTIVE));
        }
    }

    @Transactional
    public List<Work> claimDue(RunTrigger trigger) {
        Instant now = clock.instant().truncatedTo(ChronoUnit.MICROS);
        return sources.lockDue(now, batch).stream().map(source -> claim(source, trigger, now)).toList();
    }

    @Transactional
    public void releaseUnstarted(Work work, Instant deferUntil) {
        sources.findByIdForUpdate(work.sourceId()).filter(source -> source.holdsLease(work.leaseUntil()))
                .ifPresent(source -> source.releaseUnstarted(deferUntil));
        runs.deleteById(work.runId());
    }

    @Transactional(readOnly = true)
    public long remainingDue() {
        return sources.countDue(clock.instant());
    }

    @Transactional
    public Claim claimBaseline(UUID sourceId) {
        Source source = lock(sourceId);
        if (changes.hasVersion(sourceId)) {
            return new Claim(null, true);
        }
        Instant now = clock.instant().truncatedTo(ChronoUnit.MICROS);
        return new Claim(isLeased(source, now) ? null : claim(source, RunTrigger.BASELINE, now), false);
    }

    @Transactional(readOnly = true)
    public BaselineProgress baselineProgress(UUID sourceId) {
        boolean running = sources.findById(sourceId).map(source -> isLeased(source, clock.instant())).orElse(false);
        if (changes.hasVersion(sourceId)) {
            return BaselineProgress.AVAILABLE;
        }
        return running ? BaselineProgress.RUNNING : BaselineProgress.FAILED;
    }

    @Transactional
    public Work claimManual(UUID sourceId) {
        Source source = lock(sourceId);
        Instant now = clock.instant().truncatedTo(ChronoUnit.MICROS);
        Instant next = runs.findFirstBySourceIdAndTriggerOrderByStartedAtDesc(sourceId, RunTrigger.MANUAL)
                .map(run -> run.getStartedAt().plus(MANUAL_WINDOW))
                .orElse(now);
        if (next.isAfter(now)) {
            throw new RateLimitedException(ErrorCode.CHECK_RATE_LIMITED, "Wait before checking this source again.",
                    Duration.between(now, next));
        }
        if (isLeased(source, now)) {
            throw new RateLimitedException(ErrorCode.CHECK_RATE_LIMITED, "A check is already running for this source.",
                    Duration.ofSeconds(1));
        }
        return claim(source, RunTrigger.MANUAL, now);
    }

    private Source lock(UUID sourceId) {
        return sources.findByIdForUpdate(sourceId).orElseThrow(() -> new NotFoundException("The source was not found."));
    }

    private static boolean isLeased(Source source, Instant now) {
        return source.getClaimedUntil() != null && source.getClaimedUntil().isAfter(now);
    }

    private Work claim(Source source, RunTrigger trigger, Instant now) {
        Instant until = now.plus(lease);
        source.claimUntil(until);
        MonitorRun run = runs.save(new MonitorRun(source, trigger, now));
        return new Work(source.getId(), run.getId(), source.getCanonicalUrl(), source.getEtag(), source.getLastModified(),
                until, trigger, now);
    }

    record Claim(Work work, boolean hasVersion) {}

    enum BaselineProgress {
        RUNNING,
        AVAILABLE,
        FAILED
    }

    record Work(UUID sourceId, UUID runId, String url, String etag, String lastModified, Instant leaseUntil,
                RunTrigger trigger, Instant startedAt) {}
}
