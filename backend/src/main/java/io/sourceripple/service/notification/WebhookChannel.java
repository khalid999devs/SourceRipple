package io.sourceripple.service.notification;

import io.sourceripple.config.SourceRippleProperties;
import io.sourceripple.entity.WebhookDelivery;
import io.sourceripple.entity.WebhookEndpoint;
import io.sourceripple.repository.WebhookDeliveryRepository;
import io.sourceripple.repository.WebhookEndpointRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Component;

// Only writes outbox rows. Sending happens after the surrounding transaction commits.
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
        // The same change in the web app, for a person who clicks the link in a chat message or a ticket.
        body.put("changeUrl", publicBaseUrl + "/app/changes/" + change.changeEventId()
                + "?project=" + notification.target().projectId());
        return body;
    }

    public static String newEventId() {
        return "evt_" + UUID.randomUUID().toString().replace("-", "");
    }

    private static String trimSlash(String url) {
        return url == null ? "" : url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}
