package io.sourceripple.service.change;

import io.sourceripple.repository.ChangeEventRepository;
import io.sourceripple.security.OrganizationResolver;
import io.sourceripple.security.ResourceType;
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
