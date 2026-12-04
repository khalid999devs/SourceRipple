package io.sourceripple.service.notification;

import io.sourceripple.entity.Notification;
import io.sourceripple.repository.NotificationRepository;
import io.sourceripple.service.organization.WorkspaceMembershipLookup;
import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Component;

@Component
public class InAppChannel implements NotificationChannel {

    private final NotificationRepository notifications;
    private final WorkspaceMembershipLookup memberships;
    private final Clock clock;

    public InAppChannel(NotificationRepository notifications, WorkspaceMembershipLookup memberships, Clock clock) {
        this.notifications = notifications;
        this.memberships = memberships;
        this.clock = clock;
    }

    @Override
    public void deliver(ChangeNotification notification) {
        Instant now = clock.instant();
        var target = notification.target();
        notifications.saveAll(memberships.memberIds(target.organizationId()).stream()
                .map(userId -> new Notification(userId, target.projectId(), notification.kind(),
                        notification.change().changeEventId(), notification.focusImpactId(),
                        notification.message(), now))
                .toList());
    }
}
