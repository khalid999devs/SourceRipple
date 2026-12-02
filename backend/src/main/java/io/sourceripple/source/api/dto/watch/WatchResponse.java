package io.sourceripple.source.api.dto.watch;

import io.sourceripple.content.domain.SourceKind;
import io.sourceripple.source.domain.model.Source;
import io.sourceripple.source.domain.model.Watch;
import io.sourceripple.source.domain.model.WatchMode;
import io.sourceripple.source.domain.model.WatchStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record WatchResponse(
        UUID watchId,
        UUID projectId,
        UUID sourceId,
        String canonicalUrl,
        SourceKind kind,
        String name,
        WatchMode mode,
        List<String> sectionKeys,
        int intervalHours,
        boolean notifyOnChange,
        WatchStatus status,
        Instant nextCheckAt,
        Instant lastCheckedAt,
        Instant lastSuccessAt,
        String lastErrorCode,
        Instant createdAt) {

    public static WatchResponse from(Watch watch) {
        Source source = watch.getSource();
        return new WatchResponse(
                watch.getId(),
                watch.getProject().getId(),
                source.getId(),
                source.getCanonicalUrl(),
                source.getKind(),
                watch.getName(),
                watch.getMode(),
                watch.getSectionKeys(),
                watch.getIntervalHours(),
                watch.isNotifyOnChange(),
                watch.getStatus(),
                source.getNextCheckAt(),
                source.getLastCheckedAt(),
                source.getLastSuccessAt(),
                source.getLastErrorCode(),
                watch.getCreatedAt());
    }
}
