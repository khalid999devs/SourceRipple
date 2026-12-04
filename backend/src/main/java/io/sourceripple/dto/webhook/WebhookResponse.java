package io.sourceripple.dto.webhook;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.sourceripple.entity.WebhookEndpoint;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

// The secret is only filled in the create response. It cannot be read again later.
@JsonInclude(JsonInclude.Include.NON_NULL)
public record WebhookResponse(UUID id, UUID projectId, String url, List<String> eventTypes, boolean enabled,
        int consecutiveFailures, Instant createdAt, String secret) {

    public static WebhookResponse from(WebhookEndpoint endpoint) {
        return from(endpoint, null);
    }

    public static WebhookResponse from(WebhookEndpoint endpoint, String secret) {
        return new WebhookResponse(endpoint.getId(), endpoint.getProject().getId(), endpoint.getUrl(),
                endpoint.getEventTypes(), endpoint.isEnabled(), endpoint.getConsecutiveFailures(),
                endpoint.getCreatedAt(), secret);
    }
}
