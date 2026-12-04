package io.sourceripple.service.dependency;

import io.sourceripple.repository.DependencyRepository;
import io.sourceripple.security.OrganizationResolver;
import io.sourceripple.security.ResourceType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
class DependencyOrganizationResolver implements OrganizationResolver {

    private final DependencyRepository dependencies;

    DependencyOrganizationResolver(DependencyRepository dependencies) {
        this.dependencies = dependencies;
    }

    @Override
    public ResourceType resourceType() {
        return ResourceType.DEPENDENCY;
    }

    @Override
    public Optional<UUID> organizationOf(UUID dependencyId) {
        return dependencies.findOrganizationIdById(dependencyId);
    }

    @Override
    public boolean belongsToProject(UUID resourceId, UUID projectId) {
        return dependencies.existsByIdAndWatchProjectId(resourceId, projectId);
    }
}
