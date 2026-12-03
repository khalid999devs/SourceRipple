package io.sourceripple.integration.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.sourceripple.integration.domain.ApiKey;
import io.sourceripple.integration.domain.ApiKeyScope;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** {@code key} is only filled in the create response. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiKeyResponse(UUID id, UUID projectId, String name, String prefix, List<ApiKeyScope> scopes,
        Instant createdAt, Instant lastUsedAt, Instant revokedAt, String key) {

    public static ApiKeyResponse from(ApiKey key, String plain) {
        return new ApiKeyResponse(key.getId(), key.getProjectId(), key.getName(), key.getKeyPrefix(), key.getScopes(),
                key.getCreatedAt(), key.getLastUsedAt(), key.getRevokedAt(), plain);
    }
}
