package io.sourceripple.monitor.application;

import io.sourceripple.monitor.domain.model.RunOutcome;

public record CheckResult(RunOutcome outcome, Integer httpStatus, long durationMs) {}
