package io.sourceripple.service.monitor;

import io.sourceripple.dto.monitor.CheckResult;
import io.sourceripple.entity.Impact;
import io.sourceripple.entity.MonitorRun;
import io.sourceripple.entity.Source;
import io.sourceripple.entity.Watch;
import io.sourceripple.entity.enums.NotificationKind;
import io.sourceripple.entity.enums.RunOutcome;
import io.sourceripple.entity.enums.RunTrigger;
import io.sourceripple.entity.enums.SourceStatus;
import io.sourceripple.entity.enums.WatchStatus;
import io.sourceripple.exception.ErrorCode;
import io.sourceripple.repository.MonitorRunRepository;
import io.sourceripple.repository.SourceRepository;
import io.sourceripple.repository.WatchRepository;
import io.sourceripple.service.SourceRippleMetrics;
import io.sourceripple.service.change.ChangeDetectionService;
import io.sourceripple.service.change.SectionDiffService.ChangedSection;
import io.sourceripple.service.content.NormalizedDocument;
import io.sourceripple.service.dependency.SectionRenameService;
import io.sourceripple.service.fetch.FetchResult;
import io.sourceripple.service.impact.ImpactService;
import io.sourceripple.service.monitor.MonitorScheduler.Work;
import io.sourceripple.service.notification.ChangeNotification.Change;
import io.sourceripple.service.notification.NotificationDispatcher;
import io.sourceripple.service.notification.NotificationService;
import io.sourceripple.service.watch.SourceCapacity;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CheckOutcomeService {

    private final SourceRepository sources;
    private final WatchRepository watches;
    private final MonitorRunRepository runs;
    private final ChangeDetectionService changes;
    private final Clock clock;
    private final SourceCapacity capacity;
    private final RetentionService retention;
    private final ImpactService impacts;
    private final SectionRenameService renames;
    private final NotificationDispatcher dispatcher;
    private final NotificationService notifications;
    private final SourceRippleMetrics metrics;
    private final BackoffPolicy backoff = new BackoffPolicy();

    public CheckOutcomeService(SourceRepository sources, WatchRepository watches, MonitorRunRepository runs,
            ChangeDetectionService changes, Clock clock, SourceCapacity capacity, RetentionService retention,
            ImpactService impacts, SectionRenameService renames, NotificationDispatcher dispatcher,
            NotificationService notifications, SourceRippleMetrics metrics) {
        this.sources = sources;
        this.watches = watches;
        this.runs = runs;
        this.changes = changes;
        this.clock = clock;
        this.capacity = capacity;
        this.retention = retention;
        this.impacts = impacts;
        this.renames = renames;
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

        // A 304 Not Modified response has no document, so there is nothing to compare.
        ChangeDetectionService.Result result = document == null
                ? null
                : changes.record(source, document, now, response.bytes(), response.status());

        RunOutcome outcome = result == null
                ? RunOutcome.NOT_MODIFIED
                : switch (result.outcome()) {
                    case BASELINE -> RunOutcome.BASELINE;
                    case UNCHANGED -> RunOutcome.UNCHANGED;
                    case CHANGED -> RunOutcome.CHANGED;
                };

        if (work.trigger() == RunTrigger.MANUAL) {
            recoverWatches(source, now);
        }

        if (result != null && result.changeEventId() != null) {
            List<Impact> created = impacts.createImpacts(
                    result.changeEventId(), source.getId(), result.changedSections());
            // After the impacts, so a dependency on a renamed section is told once under its old key.
            renames.follow(source.getId(), result.changedSections());

            List<Watch> activeWatches =
                    watches.findBySourceIdAndStatusAndProjectArchivedAtIsNull(source.getId(), WatchStatus.ACTIVE);
            Set<String> changedKeys =
                    result.changedSections().stream().map(ChangedSection::key).collect(Collectors.toSet());

            dispatcher.dispatchChange(new Change(result.changeEventId(), source.getId(), now),
                    source.getCanonicalUrl(), activeWatches, created, changedKeys);
        }

        if (result != null && result.storedVersion()) {
            retention.prune(source.getId());
        }

        Instant next = source.getCheckIntervalSeconds() == null
                ? null
                : backoff.nextCheckAt(now, source.getCheckIntervalSeconds());

        // Keep the old cache headers when a 304 response did not send new ones.
        String etag = document == null && response.etag() == null ? source.getEtag() : response.etag();
        String lastModified = document == null && response.lastModified() == null
                ? source.getLastModified()
                : response.lastModified();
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

    public record Failure(String code, Integer httpStatus, boolean retryable, boolean unsupported, String retryAfter, Long bytes) {}
}
