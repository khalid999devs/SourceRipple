package io.sourceripple.service.impact;

import io.sourceripple.repository.ImpactRepository;
import io.sourceripple.security.OrganizationResolver;
import io.sourceripple.security.ResourceType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
class ImpactOrganizationResolver implements OrganizationResolver {

    private final ImpactRepository impacts;

    ImpactOrganizationResolver(ImpactRepository impacts) {
        this.impacts = impacts;
    }

    @Override
    public ResourceType resourceType() {
        return ResourceType.IMPACT;
    }

    @Override
    public Optional<UUID> organizationOf(UUID impactId) {
        return impacts.findOrganizationIdById(impactId);
    }

    @Override
    public boolean belongsToProject(UUID resourceId, UUID projectId) {
        return impacts.existsByIdAndProjectId(resourceId, projectId);
    }
}
