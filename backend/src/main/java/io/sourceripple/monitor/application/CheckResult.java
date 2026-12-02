package io.sourceripple.monitor.application;

import io.sourceripple.monitor.domain.model.RunOutcome;
import java.util.UUID;

public record CheckResult(RunOutcome outcome, Integer httpStatus, long durationMs, UUID changeEventId) {}
