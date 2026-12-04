package io.sourceripple.service.watch;

import io.sourceripple.config.SourceRippleProperties;
import io.sourceripple.dto.watch.WatchPreviewRequest;
import io.sourceripple.dto.watch.WatchPreviewResponse;
import io.sourceripple.exception.ErrorCode;
import io.sourceripple.exception.RateLimitedException;
import io.sourceripple.exception.RobotsDisallowedException;
import io.sourceripple.exception.SourceFetchFailedException;
import io.sourceripple.security.RateLimiter;
import io.sourceripple.service.content.ContentInspector;
import io.sourceripple.service.content.ContentWarning;
import io.sourceripple.service.content.NormalizedDocument;
import io.sourceripple.service.content.SourceAdapterFactory;
import io.sourceripple.service.fetch.FetchPurpose;
import io.sourceripple.service.fetch.FetchRequest;
import io.sourceripple.service.fetch.FetchResult;
import io.sourceripple.service.fetch.GlobalFetchLimits;
import io.sourceripple.service.fetch.UrlCanonicalizer;
import io.sourceripple.service.fetch.WebFetcher;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

@Service
public class WatchPreviewService {

    private final WebFetcher fetcher;
    private final UrlCanonicalizer canonicalizer;
    private final SourceAdapterFactory adapters;
    private final ContentInspector inspector;
    private final GlobalFetchLimits limits;
    private final RateLimiter rateLimiter;
    private final SourceRippleProperties.Limit previewLimit;

    public WatchPreviewService(
            WebFetcher fetcher,
            UrlCanonicalizer canonicalizer,
            SourceAdapterFactory adapters,
            ContentInspector inspector,
            GlobalFetchLimits limits,
            RateLimiter rateLimiter,
            SourceRippleProperties properties) {
        this.fetcher = fetcher;
        this.canonicalizer = canonicalizer;
        this.adapters = adapters;
        this.inspector = inspector;
        this.limits = limits;
        this.rateLimiter = rateLimiter;
        this.previewLimit = properties.rateLimit().preview();
    }

    @PreAuthorize("hasRole('MAINTAINER') and @access.canWriteProject(#projectId)")
    public WatchPreviewResponse preview(UUID projectId, WatchPreviewRequest request, UUID userId) {
        requireWithinRateLimit(userId);
        String requestedUrl = canonicalizer.canonicalize(request.url()).value();

        FetchResult result;

        try {
            result = fetcher.fetch(FetchRequest.get(requestedUrl, FetchPurpose.PREVIEW));
        } catch (RobotsDisallowedException disallowed) {
            return WatchPreviewResponse.robotsDisallowed(requestedUrl);
        }

        requireSuccess(result);

        NormalizedDocument document =
                adapters.adapt(result.mediaType(), result.body(), result.declaredCharset(), result.finalUrl());
        List<ContentWarning> warnings = inspector.warnings(document, result.body().length, limits.largePageBytes());
        return WatchPreviewResponse.of(requestedUrl, document, warnings);
    }

    private void requireWithinRateLimit(UUID userId) {
        rateLimiter
                .tryAcquire("preview:user:" + userId, previewLimit.requests(), previewLimit.window())
                .ifPresent(wait -> {
                    throw new RateLimitedException(
                            ErrorCode.RATE_LIMITED, "Too many previews. Try again shortly.", wait);
                });
    }

    private static void requireSuccess(FetchResult result) {
        if (result.isSuccess()) {
            return;
        }

        int status = result.status();
        boolean retryable = status == 408 || status == 429 || status >= 500;
        throw new SourceFetchFailedException("The page answered with HTTP " + status + ".", retryable, status);
    }
}
