package io.sourceripple.controller;

import io.sourceripple.dto.PageResponse;
import io.sourceripple.dto.dependency.DependencyRequest;
import io.sourceripple.dto.dependency.DependencyResponse;
import io.sourceripple.service.dependency.DependencyService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class DependencyController {

    private final DependencyService dependencies;

    public DependencyController(DependencyService dependencies) {
        this.dependencies = dependencies;
    }

    @PostMapping("/projects/{projectId}/dependencies")
    public ResponseEntity<DependencyResponse> create(
            @PathVariable UUID projectId, @Valid @RequestBody DependencyRequest request) {
        DependencyResponse created = dependencies.create(projectId, request);
        return ResponseEntity.created(URI.create("/api/v1/dependencies/" + created.dependencyId())).body(created);
    }

    @GetMapping("/projects/{projectId}/dependencies")
    public PageResponse<DependencyResponse> list(@PathVariable UUID projectId, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return dependencies.list(projectId, page, size);
    }

    @GetMapping("/dependencies/{id}")
    public DependencyResponse get(@PathVariable UUID id) {
        return dependencies.get(id);
    }

    @PutMapping("/dependencies/{id}")
    public DependencyResponse update(@PathVariable UUID id, @Valid @RequestBody DependencyRequest request) {
        return dependencies.update(id, request);
    }

    @DeleteMapping("/dependencies/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        dependencies.delete(id);
    }
}
