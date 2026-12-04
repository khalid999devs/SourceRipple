package io.sourceripple.dto.watch;

import io.sourceripple.entity.enums.WatchStatus;
import java.time.Instant;
import java.util.UUID;

public record CreateWatchResponse(
        UUID watchId, UUID sourceId, WatchStatus status, BaselineStatus baselineStatus, Instant nextCheckAt) {}
