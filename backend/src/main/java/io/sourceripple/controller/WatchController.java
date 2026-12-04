package io.sourceripple.controller;

import io.sourceripple.dto.PageResponse;
import io.sourceripple.dto.monitor.CheckResult;
import io.sourceripple.dto.watch.CreateWatchRequest;
import io.sourceripple.dto.watch.CreateWatchResponse;
import io.sourceripple.dto.watch.MonitorRunResponse;
import io.sourceripple.dto.watch.SectionResponse;
import io.sourceripple.dto.watch.UpdateWatchRequest;
import io.sourceripple.dto.watch.VersionResponse;
import io.sourceripple.dto.watch.WatchPreviewRequest;
import io.sourceripple.dto.watch.WatchPreviewResponse;
import io.sourceripple.dto.watch.WatchResponse;
import io.sourceripple.security.AuthenticatedUser;
import io.sourceripple.service.monitor.MonitorService;
import io.sourceripple.service.watch.WatchHistoryService;
import io.sourceripple.service.watch.WatchPreviewService;
import io.sourceripple.service.watch.WatchService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class WatchController {

    private final WatchPreviewService previews;
    private final WatchService watches;
    private final WatchHistoryService history;
    private final MonitorService monitors;

    public WatchController(
            WatchPreviewService previews,
            WatchService watches,
            WatchHistoryService history,
            MonitorService monitors) {
        this.previews = previews;
        this.watches = watches;
        this.history = history;
        this.monitors = monitors;
    }

    @PostMapping("/projects/{projectId}/watches")
    public ResponseEntity<CreateWatchResponse> create(
            @PathVariable UUID projectId,
            @Valid @RequestBody CreateWatchRequest request,
            @AuthenticationPrincipal AuthenticatedUser user) {
        CreateWatchResponse response = watches.create(projectId, request, user.getId());
        return ResponseEntity.created(URI.create("/api/v1/watches/" + response.watchId())).body(response);
    }

    @GetMapping("/projects/{projectId}/watches")
    public PageResponse<WatchResponse> list(
            @PathVariable UUID projectId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return watches.list(projectId, page, size);
    }

    @GetMapping("/watches/{watchId}")
    public WatchResponse get(@PathVariable UUID watchId) {
        return watches.get(watchId);
    }

    @PatchMapping("/watches/{watchId}")
    public WatchResponse update(@PathVariable UUID watchId, @Valid @RequestBody UpdateWatchRequest request) {
        return watches.update(watchId, request);
    }

    @DeleteMapping("/watches/{watchId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID watchId) {
        watches.delete(watchId);
    }

    @GetMapping("/watches/{watchId}/sections")
    public List<SectionResponse> sections(@PathVariable UUID watchId) {
        return history.latestSections(watches.get(watchId).sourceId());
    }

    @GetMapping("/watches/{watchId}/versions")
    public PageResponse<VersionResponse> versions(
            @PathVariable UUID watchId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return history.versions(watches.get(watchId).sourceId(), page, size);
    }

    @GetMapping("/watches/{watchId}/runs")
    public PageResponse<MonitorRunResponse> runs(
            @PathVariable UUID watchId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return history.runs(watches.get(watchId).sourceId(), page, size);
    }

    @PostMapping("/watches/{watchId}/check")
    public CheckResult check(@PathVariable UUID watchId) {
        return monitors.checkSource(watches.requireManualSource(watchId));
    }

    @PostMapping("/projects/{projectId}/watches/preview")
    public WatchPreviewResponse preview(
            @PathVariable UUID projectId,
            @Valid @RequestBody WatchPreviewRequest request,
            @AuthenticationPrincipal AuthenticatedUser user) {
        return previews.preview(projectId, request, user.getId());
    }
}
