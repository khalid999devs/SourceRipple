package io.sourceripple.dto.demo;

public enum SignatureResult {
    VALID,
    INVALID_TIMESTAMP,
    TIMESTAMP_OUTSIDE_WINDOW,
    INVALID_SIGNATURE,
    SECRET_UNAVAILABLE
}
