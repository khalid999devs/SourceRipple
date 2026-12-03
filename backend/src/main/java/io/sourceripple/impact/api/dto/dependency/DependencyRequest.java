package io.sourceripple.impact.api.dto.dependency;

import io.sourceripple.impact.domain.model.ObjectType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Map;
import java.util.UUID;

public record DependencyRequest(
        UUID watchId,
        @Size(max = 500) String sectionKey,
        @NotNull ObjectType objectType,
        @NotBlank @Size(max = 160) String externalId,
        @NotBlank @Size(max = 200) String displayName,
        @Size(max = 2000) String description,
        Map<String, Object> metadata,
        Boolean active) {}
