package io.sourceripple.monitor.application;

import io.sourceripple.content.domain.NormalizedDocument;
import io.sourceripple.diff.application.ChangeDetectionService;
import io.sourceripple.monitor.application.MonitorScheduler.Work;
import io.sourceripple.monitor.domain.BackoffPolicy;
import io.sourceripple.monitor.domain.model.MonitorRun;
import io.sourceripple.monitor.domain.model.RunOutcome;
import io.sourceripple.monitor.domain.repository.MonitorRunRepository;
import io.sourceripple.shared.api.ErrorCode;
import io.sourceripple.source.application.fetch.FetchResult;
import io.sourceripple.source.domain.model.Source;
import io.sourceripple.source.domain.model.WatchStatus;
import io.sourceripple.source.domain.repository.SourceRepository;
import io.sourceripple.source.domain.repository.WatchRepository;
import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class CheckOutcomeService {

    private final SourceRepository sources;
    private final WatchRepository watches;
    private final MonitorRunRepository runs;
    private final ChangeDetectionService changes;
    private final Clock clock;
    private final BackoffPolicy backoff = new BackoffPolicy();

    CheckOutcomeService(SourceRepository sources, WatchRepository watches, MonitorRunRepository runs,
            ChangeDetectionService changes, Clock clock) {
        this.sources = sources;
        this.watches = watches;
        this.runs = runs;
        this.changes = changes;
        this.clock = clock;
    }

    @Transactional
    public CheckResult success(Work work, FetchResult response, NormalizedDocument document, long durationMs) {
        Source source = sources.findByIdForUpdate(work.sourceId()).orElse(null);
        Instant now = clock.instant();
        if (source == null || !source.holdsLease(work.leaseUntil())) {
            return stale(work, now, durationMs);
        }

        RunOutcome outcome = document == null
                ? RunOutcome.NOT_MODIFIED
                : switch (changes.record(source, document, now, response.bytes(), response.status())) {
                    case BASELINE -> RunOutcome.BASELINE;
                    case UNCHANGED -> RunOutcome.UNCHANGED;
                    case CHANGED -> RunOutcome.CHANGED;
                };
        Instant next = source.getCheckIntervalSeconds() == null
                ? null : backoff.nextCheckAt(now, source.getCheckIntervalSeconds());
        String etag = document == null && response.etag() == null ? source.getEtag() : response.etag();
        String lastModified = document == null && response.lastModified() == null
                ? source.getLastModified() : response.lastModified();
        source.recordSuccess(document == null ? null : document.kind(), now, next, etag, lastModified);
        return finish(work, now, outcome, response.status(), null, durationMs, response.bytes());
    }

    @Transactional
    public CheckResult failure(Work work, Failure failure, long durationMs) {
        Source source = sources.findByIdForUpdate(work.sourceId()).orElse(null);
        Instant now = clock.instant();
        if (source == null || !source.holdsLease(work.leaseUntil())) {
            return stale(work, now, durationMs);
        }

        int failures = source.getConsecutiveFailures() + 1;
        boolean shouldRetry = failure.retryable() && failures < 5;
        Instant next = shouldRetry ? backoff.retryAt(now, failures, failure.retryAfter()) : null;
        source.recordFailure(now, next, failure.code());
        if (!shouldRetry) {
            watches.findBySourceIdAndStatus(source.getId(), WatchStatus.ACTIVE)
                    .forEach(watch -> watch.markCheckFailed(failure.unsupported()));
            source.updateSchedule(null, now);
        }

        RunOutcome outcome = failure.code().equals(ErrorCode.SOURCE_FETCH_BLOCKED.name()) ? RunOutcome.BLOCKED
                : failure.retryable() ? RunOutcome.FAILED_RETRYABLE : RunOutcome.FAILED_PERMANENT;
        return finish(work, now, outcome, failure.httpStatus(), failure.code(), durationMs, failure.bytes());
    }

    private CheckResult stale(Work work, Instant now, long durationMs) {
        return finish(work, now, RunOutcome.FAILED_RETRYABLE, null, ErrorCode.SOURCE_FETCH_FAILED.name(), durationMs, null);
    }

    private CheckResult finish(Work work, Instant now, RunOutcome outcome, Integer status, String error,
            long durationMs, Long bytes) {
        runs.findById(work.runId()).ifPresent(run -> run.finish(now, outcome, status, error, durationMs, bytes));
        return new CheckResult(outcome, status, durationMs);
    }

    record Failure(String code, Integer httpStatus, boolean retryable, boolean unsupported, String retryAfter, Long bytes) {}
}
