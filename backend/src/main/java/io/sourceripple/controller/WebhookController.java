package io.sourceripple.controller;

import io.sourceripple.dto.PageResponse;
import io.sourceripple.dto.webhook.CreateWebhookRequest;
import io.sourceripple.dto.webhook.UpdateWebhookRequest;
import io.sourceripple.dto.webhook.WebhookDeliveryResponse;
import io.sourceripple.dto.webhook.WebhookResponse;
import io.sourceripple.service.webhook.WebhookService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class WebhookController {

    private final WebhookService webhooks;

    public WebhookController(WebhookService webhooks) {
        this.webhooks = webhooks;
    }

    @PostMapping("/projects/{projectId}/webhooks")
    public ResponseEntity<WebhookResponse> create(@PathVariable UUID projectId,
            @Valid @RequestBody CreateWebhookRequest request) {
        WebhookResponse created = webhooks.create(projectId, request);
        return ResponseEntity.created(URI.create("/api/v1/webhooks/" + created.id())).body(created);
    }

    @GetMapping("/projects/{projectId}/webhooks")
    public List<WebhookResponse> list(@PathVariable UUID projectId) {
        return webhooks.list(projectId);
    }

    @GetMapping("/webhooks/{id}")
    public WebhookResponse get(@PathVariable UUID id) {
        return webhooks.get(id);
    }

    @PatchMapping("/webhooks/{id}")
    public WebhookResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateWebhookRequest request) {
        return webhooks.update(id, request);
    }

    @DeleteMapping("/webhooks/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        webhooks.delete(id);
    }

    @GetMapping("/webhooks/{id}/deliveries")
    public PageResponse<WebhookDeliveryResponse> deliveries(@PathVariable UUID id,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return webhooks.deliveries(id, page, size);
    }
}
