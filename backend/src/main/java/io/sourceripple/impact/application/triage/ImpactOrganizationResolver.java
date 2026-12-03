package io.sourceripple.impact.application.triage;

import io.sourceripple.identity.application.access.OrganizationResolver;
import io.sourceripple.identity.application.access.ResourceType;
import io.sourceripple.impact.domain.repository.ImpactRepository;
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
