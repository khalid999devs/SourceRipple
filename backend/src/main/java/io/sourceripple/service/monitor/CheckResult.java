package io.sourceripple.service.monitor;

import io.sourceripple.entity.enums.RunOutcome;
import java.util.UUID;

public record CheckResult(RunOutcome outcome, Integer httpStatus, long durationMs, UUID changeEventId) {}
