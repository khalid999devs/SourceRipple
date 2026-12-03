package io.sourceripple.diff.application;

import io.sourceripple.diff.domain.repository.ChangeEventRepository;
import io.sourceripple.identity.application.access.OrganizationResolver;
import io.sourceripple.identity.application.access.ResourceType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
class ChangeOrganizationResolver implements OrganizationResolver {

    private final ChangeEventRepository changes;

    ChangeOrganizationResolver(ChangeEventRepository changes) {
        this.changes = changes;
    }

    @Override
    public ResourceType resourceType() {
        return ResourceType.CHANGE;
    }

    @Override
    public Optional<UUID> organizationOf(UUID changeId) {
        return changes.findOrganizationIdById(changeId);
    }

    @Override
    public boolean belongsToProject(UUID resourceId, UUID projectId) {
        return changes.isWatchedByProject(resourceId, projectId);
    }
}
