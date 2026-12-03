package io.sourceripple.identity.application.access;

import java.util.Optional;
import java.util.UUID;

public interface OrganizationResolver {

    ResourceType resourceType();

    Optional<UUID> organizationOf(UUID resourceId);

    /** Whether a project-scoped API key may see this resource. Types keys never reach keep the default. */
    default boolean belongsToProject(UUID resourceId, UUID projectId) {
        return false;
    }
}
