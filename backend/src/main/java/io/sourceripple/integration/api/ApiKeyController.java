package io.sourceripple.integration.api;

import io.sourceripple.integration.api.dto.ApiKeyResponse;
import io.sourceripple.integration.api.dto.CreateApiKeyRequest;
import io.sourceripple.integration.application.ApiKeyService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Project API keys. Registered only when {@code sourceripple.features.api-keys} is true. */
@RestController
@RequestMapping("/api/v1")
@ConditionalOnProperty(name = "sourceripple.features.api-keys", havingValue = "true")
class ApiKeyController {

    private final ApiKeyService keys;

    ApiKeyController(ApiKeyService keys) {
        this.keys = keys;
    }

    @PostMapping("/projects/{projectId}/api-keys")
    ResponseEntity<ApiKeyResponse> create(@PathVariable UUID projectId,
            @Valid @RequestBody CreateApiKeyRequest request) {
        ApiKeyResponse created = keys.create(projectId, request);
        return ResponseEntity.created(URI.create("/api/v1/projects/" + projectId + "/api-keys")).body(created);
    }

    @GetMapping("/projects/{projectId}/api-keys")
    List<ApiKeyResponse> list(@PathVariable UUID projectId) {
        return keys.list(projectId);
    }

    @DeleteMapping("/api-keys/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void revoke(@PathVariable UUID id) {
        keys.revoke(id);
    }
}
