package io.sourceripple.notify.api;

import io.sourceripple.notify.api.dto.WebhookDeliveryResponse;
import io.sourceripple.notify.application.webhook.WebhookEndpointService;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Sends a test ping to a webhook. Off unless {@code sourceripple.features.webhook-test} is true. */
@RestController
@RequestMapping("/api/v1")
@ConditionalOnProperty(name = "sourceripple.features.webhook-test", havingValue = "true")
class WebhookTestController {

    private final WebhookEndpointService webhooks;

    WebhookTestController(WebhookEndpointService webhooks) {
        this.webhooks = webhooks;
    }

    @PostMapping("/webhooks/{id}/test")
    WebhookDeliveryResponse test(@PathVariable UUID id) {
        return webhooks.ping(id);
    }
}
