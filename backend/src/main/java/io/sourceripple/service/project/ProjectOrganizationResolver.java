package io.sourceripple.service.project;

import io.sourceripple.repository.ProjectRepository;
import io.sourceripple.security.OrganizationResolver;
import io.sourceripple.security.ResourceType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ProjectOrganizationResolver implements OrganizationResolver {

    private final ProjectRepository projects;

    public ProjectOrganizationResolver(ProjectRepository projects) {
        this.projects = projects;
    }

    @Override
    public ResourceType resourceType() {
        return ResourceType.PROJECT;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UUID> organizationOf(UUID projectId) {
        return projects.findOrganizationIdById(projectId);
    }

    @Override
    public boolean belongsToProject(UUID resourceId, UUID projectId) {
        return resourceId.equals(projectId);
    }
}
