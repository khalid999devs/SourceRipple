package io.sourceripple.source.api.dto.watch;

import io.sourceripple.source.application.watch.BaselineRunner;
import io.sourceripple.source.domain.model.WatchStatus;
import java.time.Instant;
import java.util.UUID;

public record CreateWatchResponse(
        UUID watchId, UUID sourceId, WatchStatus status, BaselineRunner.Status baselineStatus, Instant nextCheckAt) {}
