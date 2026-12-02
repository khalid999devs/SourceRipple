package io.sourceripple.monitor.application;

import io.sourceripple.content.application.ContentInspector;
import io.sourceripple.content.application.SourceAdapterFactory;
import io.sourceripple.content.application.UnsupportedContentException;
import io.sourceripple.content.domain.NormalizedDocument;
import io.sourceripple.monitor.application.CheckOutcomeService.Failure;
import io.sourceripple.monitor.application.MonitorScheduler.Claim;
import io.sourceripple.monitor.application.MonitorScheduler.Work;
import io.sourceripple.monitor.domain.model.RunOutcome;
import io.sourceripple.shared.api.ErrorCode;
import io.sourceripple.source.application.fetch.FetchPurpose;
import io.sourceripple.source.application.fetch.FetchRequest;
import io.sourceripple.source.application.fetch.FetchResult;
import io.sourceripple.source.application.fetch.WebFetcher;
import io.sourceripple.source.application.fetch.failure.RobotsDisallowedException;
import io.sourceripple.source.application.fetch.failure.SourceFetchBlockedException;
import io.sourceripple.source.application.fetch.failure.SourceFetchFailedException;
import io.sourceripple.source.application.watch.BaselineRunner;
import java.time.Duration;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(propagation = Propagation.NEVER)
public class MonitorService implements BaselineRunner {

    private static final Duration CHECK_BUDGET = Duration.ofSeconds(15);

    private final MonitorScheduler scheduler;
    private final CheckOutcomeService outcomes;
    private final WebFetcher fetcher;
    private final SourceAdapterFactory adapters;
    private final ContentInspector inspector;

    public MonitorService(MonitorScheduler scheduler, CheckOutcomeService outcomes, WebFetcher fetcher,
            SourceAdapterFactory adapters, ContentInspector inspector) {
        this.scheduler = scheduler;
        this.outcomes = outcomes;
        this.fetcher = fetcher;
        this.adapters = adapters;
        this.inspector = inspector;
    }

    @Override
    public Status runBaseline(UUID sourceId) {
        long start = System.nanoTime();
        Claim claim = scheduler.claimBaseline(sourceId);
        if (claim.hasVersion()) {
            return Status.ALREADY_AVAILABLE;
        }
        if (claim.work() == null) {
            return Status.FAILED;
        }
        CheckResult result = check(claim.work(), FetchPurpose.BASELINE, start);
        return result.outcome() == RunOutcome.BASELINE ? Status.READY : Status.FAILED;
    }

    public CheckResult checkSource(UUID sourceId) {
        long start = System.nanoTime();
        return check(scheduler.claimManual(sourceId), FetchPurpose.MANUAL, start);
    }

    private CheckResult check(Work work, FetchPurpose purpose, long start) {
        FetchResult response = null;
        try {
            Duration remaining = CHECK_BUDGET.minusNanos(System.nanoTime() - start);
            if (remaining.isZero() || remaining.isNegative()) {
                throw SourceFetchFailedException.retryable("The check ran out of time.");
            }
            FetchRequest request = FetchRequest.conditional(work.url(), work.etag(), work.lastModified(), purpose)
                    .withTimeout(remaining);
            response = fetcher.fetch(request);
            if (response.isNotModified() && purpose != FetchPurpose.BASELINE) {
                return outcomes.success(work, response, null, elapsedMs(start));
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
            return outcomes.success(work, response, document, elapsedMs(start));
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

    private CheckResult recordHttpFailure(Work work, FetchResult response, long start) {
        int status = response.status();
        boolean retryable = status == 408 || status == 429 || status >= 500;
        return outcomes.failure(work, new Failure(ErrorCode.SOURCE_FETCH_FAILED.name(), status, retryable, false,
                response.retryAfter(), response.bytes()), elapsedMs(start));
    }

    private static long elapsedMs(long start) {
        return Duration.ofNanos(System.nanoTime() - start).toMillis();
    }
}
