package io.sourceripple.notify.application;

import io.sourceripple.notify.domain.ChangeNotification;
import io.sourceripple.notify.domain.NotificationChannel;
import io.sourceripple.notify.domain.model.Notification;
import io.sourceripple.notify.domain.repository.NotificationRepository;
import io.sourceripple.workspace.application.WorkspaceMembershipLookup;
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
