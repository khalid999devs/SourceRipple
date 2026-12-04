package io.sourceripple.dto.watch;

import io.sourceripple.entity.Source;
import io.sourceripple.entity.Watch;
import io.sourceripple.entity.enums.SourceKind;
import io.sourceripple.entity.enums.WatchMode;
import io.sourceripple.entity.enums.WatchStatus;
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
