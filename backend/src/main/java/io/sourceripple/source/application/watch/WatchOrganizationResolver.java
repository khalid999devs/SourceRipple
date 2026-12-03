package io.sourceripple.source.application.watch;

import io.sourceripple.identity.application.access.OrganizationResolver;
import io.sourceripple.identity.application.access.ResourceType;
import io.sourceripple.source.domain.repository.WatchRepository;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class WatchOrganizationResolver implements OrganizationResolver {

    private final WatchRepository watches;

    public WatchOrganizationResolver(WatchRepository watches) {
        this.watches = watches;
    }

    @Override
    public ResourceType resourceType() {
        return ResourceType.WATCH;
    }

    @Override
    public Optional<UUID> organizationOf(UUID watchId) {
        return watches.findOrganizationIdById(watchId);
    }

    @Override
    public boolean belongsToProject(UUID resourceId, UUID projectId) {
        return watches.existsByIdAndProjectId(resourceId, projectId);
    }
}
