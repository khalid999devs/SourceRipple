package io.sourceripple.service.webhook;

import io.sourceripple.repository.WebhookEndpointRepository;
import io.sourceripple.security.OrganizationResolver;
import io.sourceripple.security.ResourceType;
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
