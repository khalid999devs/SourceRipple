package io.sourceripple.notify.application;

import io.sourceripple.notify.api.dto.NotificationListResponse;
import io.sourceripple.notify.api.dto.NotificationResponse;
import io.sourceripple.notify.domain.model.Notification;
import io.sourceripple.notify.domain.model.NotificationKind;
import io.sourceripple.notify.domain.repository.NotificationRepository;
import io.sourceripple.shared.api.error.status.NotFoundException;
import io.sourceripple.workspace.application.WorkspaceMembershipLookup;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationService {

    private static final int LIST_LIMIT = 50;

    private final NotificationRepository notifications;
    private final WorkspaceMembershipLookup memberships;
    private final Clock clock;

    public NotificationService(NotificationRepository notifications, WorkspaceMembershipLookup memberships,
            Clock clock) {
        this.notifications = notifications;
        this.memberships = memberships;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public NotificationListResponse listMine(UUID userId) {
        return new NotificationListResponse(
                notifications.findForRecipient(userId, PageRequest.of(0, LIST_LIMIT)).stream()
                        .map(NotificationResponse::from).toList(),
                notifications.countByRecipientUserIdAndReadAtIsNull(userId));
    }

    @Transactional
    public void markRead(UUID notificationId, UUID userId) {
        notifications.findByIdAndRecipientUserId(notificationId, userId)
                .orElseThrow(() -> new NotFoundException("Notification not found."))
                .markRead(clock.instant());
    }

    @Transactional
    public void markAllRead(UUID userId) {
        notifications.markAllRead(userId, clock.instant());
    }

    /** Alerts every member of a project's organization; joins the caller's transaction. */
    @Transactional
    public void notifyMembers(UUID organizationId, UUID projectId, NotificationKind kind, String message) {
        Instant now = clock.instant();
        notifications.saveAll(memberships.memberIds(organizationId).stream()
                .map(userId -> new Notification(userId, projectId, kind, null, null, message, now))
                .toList());
    }
}
