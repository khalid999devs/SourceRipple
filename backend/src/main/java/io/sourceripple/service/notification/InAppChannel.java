package io.sourceripple.service.notification;

import io.sourceripple.entity.Notification;
import io.sourceripple.repository.NotificationRepository;
import io.sourceripple.repository.OrganizationRepository;
import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Component;

@Component
public class InAppChannel implements NotificationChannel {

    private final NotificationRepository notifications;
    private final OrganizationRepository organizations;
    private final Clock clock;

    public InAppChannel(NotificationRepository notifications, OrganizationRepository organizations, Clock clock) {
        this.notifications = notifications;
        this.organizations = organizations;
        this.clock = clock;
    }

    @Override
    public void deliver(ChangeNotification notification) {
        Instant now = clock.instant();
        var target = notification.target();
        notifications.saveAll(organizations.findMemberIds(target.organizationId()).stream()
                .map(userId -> new Notification(userId, target.projectId(), notification.kind(),
                        notification.change().changeEventId(), notification.focusImpactId(),
                        notification.message(), now))
                .toList());
    }
}
