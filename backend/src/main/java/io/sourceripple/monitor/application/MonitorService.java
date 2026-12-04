package io.sourceripple.monitor.application;

import io.sourceripple.content.application.ContentInspector;
import io.sourceripple.content.application.SourceAdapterFactory;
import io.sourceripple.content.application.UnsupportedContentException;
import io.sourceripple.content.domain.NormalizedDocument;
import io.sourceripple.monitor.application.CheckOutcomeService.Failure;
import io.sourceripple.monitor.application.MonitorScheduler.BaselineProgress;
import io.sourceripple.monitor.application.MonitorScheduler.Claim;
import io.sourceripple.monitor.application.MonitorScheduler.Work;
import io.sourceripple.monitor.application.pacing.HostPacer;
import io.sourceripple.monitor.domain.model.RunOutcome;
import io.sourceripple.monitor.domain.model.RunTrigger;
import io.sourceripple.notify.application.webhook.DeliveryService;
import io.sourceripple.shared.api.ErrorCode;
import io.sourceripple.shared.infrastructure.SourceRippleMetrics;
import io.sourceripple.source.application.fetch.FetchPurpose;
import io.sourceripple.source.application.fetch.FetchRequest;
import io.sourceripple.source.application.fetch.FetchResult;
import io.sourceripple.source.application.fetch.WebFetcher;
import io.sourceripple.source.application.fetch.failure.RobotsDisallowedException;
import io.sourceripple.source.application.fetch.failure.SourceFetchBlockedException;
import io.sourceripple.source.application.fetch.failure.SourceFetchFailedException;
import io.sourceripple.source.application.watch.BaselineRunner;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(propagation = Propagation.NEVER)
public class MonitorService implements BaselineRunner {

    private static final Duration CHECK_BUDGET = Duration.ofSeconds(15);
    private static final Logger log = LoggerFactory.getLogger(MonitorService.class);

    private final MonitorScheduler scheduler;
    private final CheckOutcomeService outcomes;
    private final WebFetcher fetcher;
    private final SourceAdapterFactory adapters;
    private final ContentInspector inspector;
    private final HostPacer hostPacer;
    private final DeliveryService deliveries;
    private final SourceRippleMetrics metrics;

    public MonitorService(MonitorScheduler scheduler, CheckOutcomeService outcomes, WebFetcher fetcher,
            SourceAdapterFactory adapters, ContentInspector inspector, HostPacer hostPacer,
            DeliveryService deliveries, SourceRippleMetrics metrics) {
        this.scheduler = scheduler;
        this.outcomes = outcomes;
        this.fetcher = fetcher;
        this.adapters = adapters;
        this.inspector = inspector;
        this.hostPacer = hostPacer;
        this.deliveries = deliveries;
        this.metrics = metrics;
    }

    public void refreshGauges() {
        scheduler.refreshGauges();
    }

    public DueWorkResult runDueWork(Duration budget, RunTrigger trigger) {
        if (trigger != RunTrigger.SCHEDULED && trigger != RunTrigger.TICK) {
            throw new IllegalArgumentException("Due work requires a scheduler trigger.");
        }
        if (budget.isZero() || budget.isNegative()) {
            return new DueWorkResult(0, 0, scheduler.remainingDue());
        }

        long tickStart = System.nanoTime();
        long deadline = tickStart + budget.toNanos();
        List<Work> claims = scheduler.claimDue(trigger);
        int processed = 0;
        int delivered = 0;
        int index = 0;
        try {
            while (index < claims.size() && deadline - System.nanoTime() > 0) {
                Work work = claims.get(index++);
                Optional<Instant> deferred = hostPacer.reserve(work.url());
                if (deferred.isPresent()) {
                    scheduler.releaseUnstarted(work, deferred.get());
                    continue;
                }
                long started = System.nanoTime();
                Duration available = Duration.ofNanos(Math.max(0, deadline - started));
                delivered += dispatch(check(work, FetchPurpose.SCHEDULED, started, available));
                processed++;
            }
        } finally {
            for (; index < claims.size(); index++) {
                scheduler.releaseUnstarted(claims.get(index), null);
            }
            delivered += dispatchDue(deadline);
            metrics.schedulerTickDuration().record(System.nanoTime() - tickStart, TimeUnit.NANOSECONDS);
            scheduler.refreshGauges();
        }
        return new DueWorkResult(processed, delivered, scheduler.remainingDue());
    }

    @Override
    public Status runBaseline(UUID sourceId) {
        long start = System.nanoTime();
        Claim claim = scheduler.claimBaseline(sourceId);
        if (claim.hasVersion()) {
            return Status.ALREADY_AVAILABLE;
        }
        if (claim.work() == null) {
            return awaitBaseline(sourceId, start);
        }
        CheckResult result = check(claim.work(), FetchPurpose.BASELINE, start, CHECK_BUDGET);
        scheduler.refreshGauges();
        return result.outcome() == RunOutcome.BASELINE ? Status.READY : Status.FAILED;
    }

    private Status awaitBaseline(UUID sourceId, long start) {
        long deadline = start + CHECK_BUDGET.toNanos();
        while (deadline - System.nanoTime() > 0) {
            BaselineProgress progress = scheduler.baselineProgress(sourceId);
            if (progress != BaselineProgress.RUNNING) {
                return progress == BaselineProgress.AVAILABLE ? Status.ALREADY_AVAILABLE : Status.FAILED;
            }
            long nanos = Math.clamp(deadline - System.nanoTime(), 0, Duration.ofMillis(250).toNanos());
            try {
                Thread.sleep(Duration.ofNanos(nanos));
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                return Status.FAILED;
            }
        }
        return Status.FAILED;
    }

    public CheckResult checkSource(UUID sourceId) {
        long start = System.nanoTime();
        CheckResult result = check(scheduler.claimManual(sourceId), FetchPurpose.MANUAL, start, CHECK_BUDGET);
        dispatch(result);
        scheduler.refreshGauges();
        return result;
    }

    /** The change transaction has committed by now, so its outbox rows can be sent. */
    private int dispatch(CheckResult result) {
        if (result.changeEventId() == null) {
            return 0;
        }
        try {
            return deliveries.dispatchQueued(result.changeEventId());
        } catch (RuntimeException failure) {
            log.error("Unable to send webhooks for a change ({})", failure.getClass().getSimpleName());
            return 0;
        }
    }

    private int dispatchDue(long deadline) {
        try {
            return deliveries.dispatchDue(deadline);
        } catch (RuntimeException failure) {
            log.error("Unable to send due webhooks ({})", failure.getClass().getSimpleName());
            return 0;
        }
    }

    private CheckResult check(Work work, FetchPurpose purpose, long start, Duration budget) {
        FetchResult response = null;
        try (var ignored = MDC.putCloseable("sourceId", work.sourceId().toString())) {
            Duration maximum = budget.compareTo(CHECK_BUDGET) < 0 ? budget : CHECK_BUDGET;
            Duration remaining = maximum.minusNanos(System.nanoTime() - start);
            if (remaining.isZero() || remaining.isNegative()) {
                throw SourceFetchFailedException.retryable("The check ran out of time.");
            }
            FetchRequest request = FetchRequest.conditional(work.url(), work.etag(), work.lastModified(), purpose)
                    .withTimeout(remaining);
            long fetchStart = System.nanoTime();
            try {
                response = fetcher.fetch(request);
            } finally {
                metrics.fetchDuration().record(System.nanoTime() - fetchStart, TimeUnit.NANOSECONDS);
            }
            if (response.isNotModified() && purpose != FetchPurpose.BASELINE) {
                return recordSuccess(work, response, null, start);
            }
            if (!response.isSuccess()) {
                return recordHttpFailure(work, response, start);
            }

            NormalizedDocument document = adapters.adapt(
                    response.mediaType(), response.body(), response.declaredCharset(), response.finalUrl());
            if (inspector.isLikelyJsRendered(document)) {
                return outcomes.failure(work, new Failure("LIKELY_JS_RENDERED", response.status(), false, true,
                        null, response.bytes()), elapsedMs(start));
            }
            return recordSuccess(work, response, document, start);
        } catch (SourceFetchFailedException e) {
            return outcomes.failure(work, new Failure(e.code().name(), e.httpStatus(), e.retryable(), false,
                    null, null), elapsedMs(start));
        } catch (SourceFetchBlockedException | RobotsDisallowedException e) {
            return outcomes.failure(work, new Failure(e.code().name(), null, false, false, null, null), elapsedMs(start));
        } catch (UnsupportedContentException e) {
            return outcomes.failure(work, new Failure(e.code().name(), response == null ? null : response.status(),
                    false, true, null, response == null ? null : response.bytes()), elapsedMs(start));
        }
    }

    private CheckResult recordSuccess(Work work, FetchResult response, NormalizedDocument document, long start) {
        try {
            return outcomes.success(work, response, document, elapsedMs(start));
        } catch (RuntimeException failure) {
            log.error("Unable to record the source check ({})", failure.getClass().getSimpleName());
            return outcomes.failure(work, new Failure(ErrorCode.INTERNAL_ERROR.name(), response.status(), true,
                    false, null, response.bytes()), elapsedMs(start));
        }
    }

    private CheckResult recordHttpFailure(Work work, FetchResult response, long start) {
        int status = response.status();
        boolean retryable = status == 408 || status == 429 || status >= 500;
        return outcomes.failure(work, new Failure(ErrorCode.SOURCE_FETCH_FAILED.name(), status, retryable, false,
                response.retryAfter(), response.bytes()), elapsedMs(start));
    }

    private static long elapsedMs(long start) {
        return Duration.ofNanos(System.nanoTime() - start).toMillis();
    }

    public record DueWorkResult(int sourcesProcessed, int deliveriesAttempted, long remainingDue) {}
}
