package io.sourceripple.notify.api.dto;

import io.sourceripple.notify.domain.model.DeliveryState;
import io.sourceripple.notify.domain.model.WebhookDelivery;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record WebhookDeliveryResponse(UUID id, String eventId, String eventType, UUID changeId, DeliveryState state,
        int attemptCount, Integer lastResponseCode, String lastError, Instant nextAttemptAt, Instant deliveredAt,
        Instant createdAt, Map<String, Object> payload) {

    public static WebhookDeliveryResponse from(WebhookDelivery delivery) {
        return new WebhookDeliveryResponse(delivery.getId(), delivery.getEventId(), delivery.getEventType(),
                delivery.getChangeEventId(), delivery.getState(), delivery.getAttemptCount(),
                delivery.getLastResponseCode(), delivery.getLastError(), delivery.getNextAttemptAt(),
                delivery.getDeliveredAt(), delivery.getCreatedAt(), delivery.getPayload());
    }
}
