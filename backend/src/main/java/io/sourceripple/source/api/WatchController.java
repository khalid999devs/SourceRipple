package io.sourceripple.source.api;

import io.sourceripple.diff.application.VersionQueryService;
import io.sourceripple.diff.application.VersionQueryService.Section;
import io.sourceripple.identity.application.access.AuthenticatedUser;
import io.sourceripple.monitor.application.CheckResult;
import io.sourceripple.monitor.application.MonitorService;
import io.sourceripple.shared.api.PageResponse;
import io.sourceripple.source.api.dto.WatchPreviewRequest;
import io.sourceripple.source.api.dto.WatchPreviewResponse;
import io.sourceripple.source.api.dto.watch.CreateWatchRequest;
import io.sourceripple.source.api.dto.watch.CreateWatchResponse;
import io.sourceripple.source.api.dto.watch.UpdateWatchRequest;
import io.sourceripple.source.api.dto.watch.WatchResponse;
import io.sourceripple.source.application.preview.WatchPreviewService;
import io.sourceripple.source.application.watch.WatchService;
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
    private final VersionQueryService versions;
    private final MonitorService monitors;

    public WatchController(WatchPreviewService previews, WatchService watches, VersionQueryService versions,
            MonitorService monitors) {
        this.previews = previews;
        this.watches = watches;
        this.versions = versions;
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
    public List<Section> sections(@PathVariable UUID watchId) {
        return versions.latestSections(watches.get(watchId).sourceId());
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
