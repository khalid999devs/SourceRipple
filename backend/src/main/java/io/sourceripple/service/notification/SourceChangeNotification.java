package io.sourceripple.service.notification;

import io.sourceripple.entity.enums.NotificationKind;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class SourceChangeNotification extends ChangeNotification {

    public static final String EVENT_TYPE = "source.changed";

    private final UUID watchId;
    private final List<String> sectionKeys;

    public SourceChangeNotification(NotificationChannel channel, Change change, Target target, UUID watchId,
            List<String> sectionKeys) {
        super(channel, change, target);
        this.watchId = watchId;
        this.sectionKeys = List.copyOf(sectionKeys);
    }

    @Override
    public NotificationKind kind() {
        return NotificationKind.SOURCE_CHANGED;
    }

    @Override
    public String eventType() {
        return EVENT_TYPE;
    }

    @Override
    public String message() {
        String sections = sectionKeys.size() == 1 ? "1 section" : sectionKeys.size() + " sections";
        return target().sourceLabel() + " changed (" + sections + ") in " + target().projectName();
    }

    @Override
    public UUID focusImpactId() {
        return null;
    }

    @Override
    public List<String> lines() {
        return sectionKeys;
    }

    @Override
    public Map<String, Object> details() {
        return Map.of("watchId", watchId.toString(), "sections", sectionKeys);
    }
}
