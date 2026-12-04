package io.sourceripple.controller;

import io.sourceripple.dto.PageResponse;
import io.sourceripple.dto.change.ChangeResponse;
import io.sourceripple.dto.change.ChangeSummaryResponse;
import io.sourceripple.service.change.ChangeService;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class ChangeController {

    private final ChangeService changes;

    public ChangeController(ChangeService changes) {
        this.changes = changes;
    }

    @GetMapping("/projects/{projectId}/changes")
    public PageResponse<ChangeSummaryResponse> list(
            @PathVariable UUID projectId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return changes.list(projectId, page, size);
    }

    @GetMapping("/changes/{id}")
    public ChangeResponse get(@PathVariable UUID id) {
        return changes.get(id);
    }
}
