package io.sourceripple.notify.api.dto;

import io.sourceripple.notify.domain.model.Notification;
import io.sourceripple.notify.domain.model.NotificationKind;
import java.time.Instant;
import java.util.UUID;

public record NotificationResponse(
        UUID id,
        NotificationKind kind,
        String message,
        UUID projectId,
        UUID changeId,
        UUID impactId,
        Instant createdAt,
        Instant readAt) {

    public static NotificationResponse from(Notification notification) {
        return new NotificationResponse(notification.getId(), notification.getKind(), notification.getMessage(),
                notification.getProjectId(), notification.getChangeEventId(), notification.getImpactId(),
                notification.getCreatedAt(), notification.getReadAt());
    }
}
