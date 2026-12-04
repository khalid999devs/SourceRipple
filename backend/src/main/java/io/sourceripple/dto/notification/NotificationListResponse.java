package io.sourceripple.dto.notification;

import java.util.List;

public record NotificationListResponse(List<NotificationResponse> items, long unreadCount) {}
