package io.sourceripple.service.notification;

import io.sourceripple.config.SourceRippleProperties;
import io.sourceripple.entity.WebhookDelivery;
import io.sourceripple.entity.WebhookEndpoint;
import io.sourceripple.entity.enums.WebhookKind;
import io.sourceripple.repository.WebhookDeliveryRepository;
import io.sourceripple.repository.WebhookEndpointRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import org.springframework.stereotype.Component;

// Slack and Discord. Like WebhookChannel it only writes outbox rows, so messages are sent after the surrounding
// transaction commits and are retried in the same way.
@Component
public class ChatChannel implements NotificationChannel {

    private final WebhookEndpointRepository endpoints;
    private final WebhookDeliveryRepository deliveries;
    private final String publicBaseUrl;
    private final Clock clock;

    public ChatChannel(WebhookEndpointRepository endpoints, WebhookDeliveryRepository deliveries,
            SourceRippleProperties properties, Clock clock) {
        this.endpoints = endpoints;
        this.deliveries = deliveries;
        String base = properties.publicBaseUrl() == null ? "" : properties.publicBaseUrl();
        this.publicBaseUrl = base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
        this.clock = clock;
    }

    @Override
    public void deliver(ChangeNotification notification) {
        Instant now = clock.instant();
        String changeUrl = publicBaseUrl + "/app/changes/" + notification.change().changeEventId()
                + "?project=" + notification.target().projectId();

        for (WebhookEndpoint endpoint : endpoints.findByProjectIdAndEnabledTrue(notification.target().projectId())) {
            if (!endpoint.getKind().isChat() || !endpoint.subscribesTo(notification.eventType())) {
                continue;
            }

            Map<String, Object> message = endpoint.getKind() == WebhookKind.SLACK
                    ? ChatMessages.slack(notification, changeUrl)
                    : ChatMessages.discord(notification, changeUrl);
            deliveries.save(new WebhookDelivery(endpoint, notification.change().changeEventId(),
                    WebhookChannel.newEventId(), notification.eventType(), message, now));
        }
    }
}
