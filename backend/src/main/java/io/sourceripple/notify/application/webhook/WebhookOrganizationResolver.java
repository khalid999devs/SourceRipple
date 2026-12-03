package io.sourceripple.notify.application.webhook;

import io.sourceripple.identity.application.access.OrganizationResolver;
import io.sourceripple.identity.application.access.ResourceType;
import io.sourceripple.notify.domain.repository.WebhookEndpointRepository;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
class WebhookOrganizationResolver implements OrganizationResolver {

    private final WebhookEndpointRepository endpoints;

    WebhookOrganizationResolver(WebhookEndpointRepository endpoints) {
        this.endpoints = endpoints;
    }

    @Override
    public ResourceType resourceType() {
        return ResourceType.WEBHOOK;
    }

    @Override
    public Optional<UUID> organizationOf(UUID webhookId) {
        return endpoints.findOrganizationIdById(webhookId);
    }
}
