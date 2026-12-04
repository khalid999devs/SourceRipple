package io.sourceripple.dto.notification;

import io.sourceripple.entity.Notification;
import io.sourceripple.entity.enums.NotificationKind;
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
