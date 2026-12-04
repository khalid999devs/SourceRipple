package io.sourceripple.dto.watch;

import io.sourceripple.entity.enums.WatchStatus;
import io.sourceripple.service.watch.BaselineRunner;
import java.time.Instant;
import java.util.UUID;

public record CreateWatchResponse(
        UUID watchId, UUID sourceId, WatchStatus status, BaselineRunner.Status baselineStatus, Instant nextCheckAt) {}
