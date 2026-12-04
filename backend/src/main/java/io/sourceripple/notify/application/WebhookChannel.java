package io.sourceripple.notify.application;

import io.sourceripple.notify.domain.ChangeNotification;
import io.sourceripple.notify.domain.NotificationChannel;
import io.sourceripple.notify.domain.model.WebhookDelivery;
import io.sourceripple.notify.domain.model.WebhookEndpoint;
import io.sourceripple.notify.domain.repository.WebhookDeliveryRepository;
import io.sourceripple.notify.domain.repository.WebhookEndpointRepository;
import io.sourceripple.shared.infrastructure.config.SourceRippleProperties;
import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Writes outbox rows; delivery happens after the surrounding transaction commits. */
@Component
public class WebhookChannel implements NotificationChannel {

    private final WebhookEndpointRepository endpoints;
    private final WebhookDeliveryRepository deliveries;
    private final String publicBaseUrl;
    private final Clock clock;

    public WebhookChannel(WebhookEndpointRepository endpoints, WebhookDeliveryRepository deliveries,
            SourceRippleProperties properties, Clock clock) {
        this.endpoints = endpoints;
        this.deliveries = deliveries;
        this.publicBaseUrl = trimSlash(properties.publicBaseUrl());
        this.clock = clock;
    }

    @Override
    public void deliver(ChangeNotification notification) {
        Instant now = clock.instant();
        for (WebhookEndpoint endpoint : endpoints.findByProjectIdAndEnabledTrue(notification.target().projectId())) {
            if (!endpoint.subscribesTo(notification.eventType())) {
                continue;
            }
            String eventId = newEventId();
            deliveries.save(new WebhookDelivery(endpoint, notification.change().changeEventId(), eventId,
                    notification.eventType(), payload(eventId, notification), now));
        }
    }

    private Map<String, Object> payload(String eventId, ChangeNotification notification) {
        var change = notification.change();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("eventId", eventId);
        body.put("type", notification.eventType());
        body.put("projectId", notification.target().projectId().toString());
        body.put("sourceId", change.sourceId().toString());
        body.put("changeId", change.changeEventId().toString());
        body.put("occurredAt", change.occurredAt().toString());
        body.putAll(notification.details());
        body.put("evidenceUrl", publicBaseUrl + "/api/v1/changes/" + change.changeEventId());
        return body;
    }

    public static String newEventId() {
        return "evt_" + UUID.randomUUID().toString().replace("-", "");
    }

    private static String trimSlash(String url) {
        return url == null ? "" : url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}
