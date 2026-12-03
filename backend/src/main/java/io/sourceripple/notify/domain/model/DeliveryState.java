package io.sourceripple.notify.domain.model;

public enum DeliveryState {
    QUEUED,
    DELIVERING,
    DELIVERED,
    RETRYING,
    FAILED
}
