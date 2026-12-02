package io.sourceripple.monitor.domain.model;

public enum RunOutcome {
    BASELINE,
    UNCHANGED,
    NOT_MODIFIED,
    CHANGED,
    FAILED_RETRYABLE,
    FAILED_PERMANENT,
    BLOCKED
}
