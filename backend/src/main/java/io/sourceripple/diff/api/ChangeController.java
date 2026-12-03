package io.sourceripple.diff.api;

import io.sourceripple.diff.application.ChangeQueryService;
import io.sourceripple.diff.application.ChangeQueryService.Evidence;
import io.sourceripple.diff.application.ChangeQueryService.Summary;
import io.sourceripple.diff.application.VersionQueryService;
import io.sourceripple.diff.application.VersionQueryService.Version;
import io.sourceripple.impact.api.dto.triage.ImpactResponse;
import io.sourceripple.impact.application.triage.ImpactQueryService;
import io.sourceripple.monitor.application.MonitorRunQueryService;
import io.sourceripple.monitor.application.MonitorRunQueryService.Run;
import io.sourceripple.shared.api.PageResponse;
import io.sourceripple.source.application.watch.WatchService;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class ChangeController {

    private final WatchService watches;
    private final VersionQueryService versions;
    private final MonitorRunQueryService runs;
    private final ChangeQueryService changes;
    private final ImpactQueryService impacts;

    public ChangeController(WatchService watches, VersionQueryService versions, MonitorRunQueryService runs,
            ChangeQueryService changes, ImpactQueryService impacts) {
        this.watches = watches;
        this.versions = versions;
        this.runs = runs;
        this.changes = changes;
        this.impacts = impacts;
    }

    @GetMapping("/watches/{watchId}/versions")
    public PageResponse<Version> versions(
            @PathVariable UUID watchId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return versions.list(watches.get(watchId).sourceId(), page, size);
    }

    @GetMapping("/watches/{watchId}/runs")
    public PageResponse<Run> runs(
            @PathVariable UUID watchId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return runs.list(watches.get(watchId).sourceId(), page, size);
    }

    @GetMapping("/projects/{projectId}/changes")
    public PageResponse<Summary> changes(@PathVariable UUID projectId, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return changes.list(projectId, page, size);
    }

    @GetMapping("/changes/{id}")
    public ChangeResponse change(@PathVariable UUID id) {
        var detail = changes.get(id);
        return new ChangeResponse(detail.change(), detail.sections(), impacts.forChange(id));
    }

    public record ChangeResponse(Summary change, List<Evidence> sections, List<ImpactResponse> affectedDependencies) {}
}
