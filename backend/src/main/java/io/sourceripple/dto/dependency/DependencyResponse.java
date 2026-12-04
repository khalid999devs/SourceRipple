package io.sourceripple.dto.dependency;

import io.sourceripple.entity.Dependency;
import io.sourceripple.entity.enums.ObjectType;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record DependencyResponse(
        UUID dependencyId,
        UUID watchId,
        UUID projectId,
        String sectionKey,
        ObjectType objectType,
        String externalId,
        String displayName,
        String description,
        Map<String, Object> metadata,
        boolean active,
        Instant createdAt) {

    public static DependencyResponse from(Dependency dependency) {
        return new DependencyResponse(dependency.getId(), dependency.getWatch().getId(),
                dependency.getWatch().getProject().getId(), dependency.getSectionKey(), dependency.getObjectType(),
                dependency.getExternalId(), dependency.getDisplayName(), dependency.getDescription(),
                dependency.getMetadata(), dependency.isActive(), dependency.getCreatedAt());
    }
}
