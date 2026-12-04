package io.sourceripple.service.watch;

import io.sourceripple.repository.WatchRepository;
import io.sourceripple.security.OrganizationResolver;
import io.sourceripple.security.ResourceType;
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
