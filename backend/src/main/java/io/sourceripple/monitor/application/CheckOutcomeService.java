package io.sourceripple.monitor.application;

import io.sourceripple.content.domain.NormalizedDocument;
import io.sourceripple.diff.application.ChangeDetectionService;
import io.sourceripple.diff.application.sections.SectionDiffService.ChangedSection;
import io.sourceripple.impact.application.triage.ImpactService;
import io.sourceripple.impact.domain.model.Impact;
import io.sourceripple.monitor.application.MonitorScheduler.Work;
import io.sourceripple.monitor.application.retention.RetentionService;
import io.sourceripple.monitor.domain.BackoffPolicy;
import io.sourceripple.monitor.domain.model.MonitorRun;
import io.sourceripple.monitor.domain.model.RunOutcome;
import io.sourceripple.monitor.domain.model.RunTrigger;
import io.sourceripple.monitor.domain.repository.MonitorRunRepository;
import io.sourceripple.notify.application.NotificationDispatcher;
import io.sourceripple.notify.application.NotificationService;
import io.sourceripple.notify.domain.ChangeNotification.Change;
import io.sourceripple.notify.domain.model.NotificationKind;
import io.sourceripple.shared.api.ErrorCode;
import io.sourceripple.shared.infrastructure.SourceRippleMetrics;
import io.sourceripple.source.application.fetch.FetchResult;
import io.sourceripple.source.application.watch.policy.SourceCapacity;
import io.sourceripple.source.domain.model.Source;
import io.sourceripple.source.domain.model.SourceStatus;
import io.sourceripple.source.domain.model.Watch;
import io.sourceripple.source.domain.model.WatchStatus;
import io.sourceripple.source.domain.repository.SourceRepository;
import io.sourceripple.source.domain.repository.WatchRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class CheckOutcomeService {

    private final SourceRepository sources;
    private final WatchRepository watches;
    private final MonitorRunRepository runs;
    private final ChangeDetectionService changes;
    private final Clock clock;
    private final SourceCapacity capacity;
    private final RetentionService retention;
    private final ImpactService impacts;
    private final NotificationDispatcher dispatcher;
    private final NotificationService notifications;
    private final SourceRippleMetrics metrics;
    private final BackoffPolicy backoff = new BackoffPolicy();

    CheckOutcomeService(SourceRepository sources, WatchRepository watches, MonitorRunRepository runs,
            ChangeDetectionService changes, Clock clock, SourceCapacity capacity, RetentionService retention,
            ImpactService impacts, NotificationDispatcher dispatcher, NotificationService notifications,
            SourceRippleMetrics metrics) {
        this.sources = sources;
        this.watches = watches;
        this.runs = runs;
        this.changes = changes;
        this.clock = clock;
        this.capacity = capacity;
        this.retention = retention;
        this.impacts = impacts;
        this.dispatcher = dispatcher;
        this.notifications = notifications;
        this.metrics = metrics;
    }

    @Transactional
    public CheckResult success(Work work, FetchResult response, NormalizedDocument document, long durationMs) {
        if (work.trigger() == RunTrigger.MANUAL) {
            capacity.lock();
        }
        Source source = sources.findByIdForUpdate(work.sourceId()).orElse(null);
        Instant now = clock.instant();
        if (source == null || !source.holdsLease(work.leaseUntil())) {
            return stale(work, now, durationMs);
        }

        ChangeDetectionService.Result result = document == null ? null
                : changes.record(source, document, now, response.bytes(), response.status());
        RunOutcome outcome = result == null
                ? RunOutcome.NOT_MODIFIED
                : switch (result.outcome()) {
                    case BASELINE -> RunOutcome.BASELINE;
                    case UNCHANGED -> RunOutcome.UNCHANGED;
                    case CHANGED -> RunOutcome.CHANGED;
                };
        if (result != null && result.changeEventId() != null) {
            List<Impact> created = impacts.createImpacts(result.changeEventId(), source.getId(),
                    result.changedSections());
            dispatcher.dispatchChange(new Change(result.changeEventId(), source.getId(), now),
                    source.getCanonicalUrl(),
                    watches.findBySourceIdAndStatusAndProjectArchivedAtIsNull(source.getId(), WatchStatus.ACTIVE),
                    created,
                    result.changedSections().stream().map(ChangedSection::key).collect(Collectors.toSet()));
        }
        if (result != null && result.storedVersion()) {
            retention.prune(source.getId());
        }
        if (work.trigger() == RunTrigger.MANUAL) {
            recoverWatches(source, now);
        }
        Instant next = source.getCheckIntervalSeconds() == null
                ? null : backoff.nextCheckAt(now, source.getCheckIntervalSeconds());
        String etag = document == null && response.etag() == null ? source.getEtag() : response.etag();
        String lastModified = document == null && response.lastModified() == null
                ? source.getLastModified() : response.lastModified();
        source.recordSuccess(document == null ? null : document.kind(), now, next, etag, lastModified);
        UUID changeEventId = result == null ? null : result.changeEventId();
        return finish(work, now, outcome, response.status(), null, durationMs, response.bytes(), changeEventId);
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
        String sourceError = potentialRemoval(work, failure.httpStatus()) ? "POTENTIAL_REMOVAL" : failure.code();
        source.recordFailure(now, next, sourceError);
        if (!shouldRetry) {
            watches.findBySourceIdAndStatus(source.getId(), WatchStatus.ACTIVE).forEach(watch -> {
                watch.markCheckFailed(failure.unsupported());
                if (watch.getStatus() == WatchStatus.ERROR && watch.getProject().getArchivedAt() == null) {
                    notifications.notifyMembers(watch.getProject().getOrganization().getId(),
                            watch.getProject().getId(), NotificationKind.SOURCE_FAILING,
                            source.getCanonicalUrl() + " is failing (" + failure.code() + ") in "
                                    + watch.getProject().getName());
                }
            });
            source.updateSchedule(null, now);
        }

        RunOutcome outcome = failure.code().equals(ErrorCode.SOURCE_FETCH_BLOCKED.name()) ? RunOutcome.BLOCKED
                : failure.retryable() ? RunOutcome.FAILED_RETRYABLE : RunOutcome.FAILED_PERMANENT;
        return finish(work, now, outcome, failure.httpStatus(), failure.code(), durationMs, failure.bytes(), null);
    }

    private void recoverWatches(Source source, Instant now) {
        List<Watch> errored = watches.findBySourceIdAndStatusAndProjectArchivedAtIsNull(source.getId(), WatchStatus.ERROR);
        if (errored.isEmpty() || source.getStatus() != SourceStatus.ACTIVE && !capacity.hasSlot()) {
            return;
        }
        errored.forEach(Watch::recoverAfterCheck);
        source.updateSchedule(watches.findMinimumInterval(source.getId(), WatchStatus.ACTIVE).orElseThrow(), now);
    }

    private boolean potentialRemoval(Work work, Integer httpStatus) {
        if (httpStatus == null || httpStatus != 404) {
            return false;
        }
        List<MonitorRun> recent = runs.findTop2BySourceIdAndOutcomeIsNotNullOrderByStartedAtDescIdDesc(work.sourceId());
        return recent.size() == 2
                && recent.stream().allMatch(run -> Integer.valueOf(404).equals(run.getHttpStatus()))
                && Duration.between(recent.getLast().getStartedAt(), work.startedAt()).compareTo(Duration.ofDays(1)) >= 0;
    }

    private CheckResult stale(Work work, Instant now, long durationMs) {
        return finish(work, now, RunOutcome.FAILED_RETRYABLE, null, ErrorCode.SOURCE_FETCH_FAILED.name(), durationMs,
                null, null);
    }

    private CheckResult finish(Work work, Instant now, RunOutcome outcome, Integer status, String error,
            long durationMs, Long bytes, UUID changeEventId) {
        runs.findById(work.runId()).ifPresent(run -> run.finish(now, outcome, status, error, durationMs, bytes));
        metrics.recordMonitorCheck(outcome.name(), work.trigger().name());
        return new CheckResult(outcome, status, durationMs, changeEventId);
    }

    record Failure(String code, Integer httpStatus, boolean retryable, boolean unsupported, String retryAfter, Long bytes) {}
}
