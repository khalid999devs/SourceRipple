package io.sourceripple.notify.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.sourceripple.notify.domain.model.WebhookEndpoint;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** {@code secret} is only filled in the create response; it is never readable again. */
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
