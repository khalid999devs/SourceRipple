package io.sourceripple.service.notification;

import io.sourceripple.entity.enums.NotificationKind;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public final class ImpactNotification extends ChangeNotification {

    public static final String EVENT_TYPE = "impact.detected";

    private final List<Item> impacts;

    public ImpactNotification(NotificationChannel channel, Change change, Target target, List<Item> impacts) {
        super(channel, change, target);
        this.impacts = List.copyOf(impacts);
    }

    @Override
    public NotificationKind kind() {
        return NotificationKind.IMPACT_DETECTED;
    }

    @Override
    public String eventType() {
        return EVENT_TYPE;
    }

    @Override
    public String message() {
        String count = impacts.size() == 1 ? "1 new impact" : impacts.size() + " new impacts";
        return count + " in " + target().projectName() + " from " + target().sourceLabel();
    }

    @Override
    public UUID focusImpactId() {
        return impacts.size() == 1 ? impacts.getFirst().impactId() : null;
    }

    @Override
    public Map<String, Object> details() {
        return Map.of("impacts", impacts.stream().map(Item::asMap).toList());
    }

    @Override
    public List<String> lines() {
        return impacts.stream()
                .map(item -> (item.externalId() == null ? "Dependency" : item.externalId()) + " · "
                        + (item.sectionKey() == null ? "whole page" : item.sectionKey()) + " · "
                        + item.confidence().toLowerCase(Locale.ROOT))
                .toList();
    }

    public List<Item> impacts() {
        return impacts;
    }

    public record Item(UUID impactId, String externalId, String sectionKey, String confidence, String reviewStatus) {

        Map<String, Object> asMap() {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("impactId", impactId.toString());
            map.put("externalId", externalId);
            map.put("sectionKey", sectionKey);
            map.put("confidence", confidence);
            map.put("reviewStatus", reviewStatus);
            return map;
        }
    }
}
