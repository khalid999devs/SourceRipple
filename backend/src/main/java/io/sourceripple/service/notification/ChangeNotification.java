package io.sourceripple.service.notification;

import io.sourceripple.entity.enums.NotificationKind;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

// Bridge pattern, abstraction side. It decides what a notification says, and any NotificationChannel can send it.
public abstract class ChangeNotification {

    private final NotificationChannel channel;
    private final Change change;
    private final Target target;

    protected ChangeNotification(NotificationChannel channel, Change change, Target target) {
        this.channel = channel;
        this.change = change;
        this.target = target;
    }

    public final void send() {
        channel.deliver(this);
    }

    public Change change() {
        return change;
    }

    public Target target() {
        return target;
    }

    public abstract NotificationKind kind();

    public abstract String eventType();

    public abstract String message();

    /** The impact a reader should land on, when there is exactly one. */
    public abstract UUID focusImpactId();

    /** Event-specific fields added to the webhook body. */
    public abstract Map<String, Object> details();

    /** One line for each thing that changed, shown under the message in a chat. Plain text, not escaped. */
    public List<String> lines() {
        return List.of();
    }

    public record Change(UUID changeEventId, UUID sourceId, Instant occurredAt) {}

    public record Target(UUID organizationId, UUID projectId, String projectName, String sourceLabel) {}
}
