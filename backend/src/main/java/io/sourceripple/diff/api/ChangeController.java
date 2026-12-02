package io.sourceripple.diff.api;

import io.sourceripple.diff.application.VersionQueryService;
import io.sourceripple.diff.application.VersionQueryService.Version;
import io.sourceripple.monitor.application.MonitorRunQueryService;
import io.sourceripple.monitor.application.MonitorRunQueryService.Run;
import io.sourceripple.shared.api.PageResponse;
import io.sourceripple.source.application.watch.WatchService;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/watches/{watchId}")
public class ChangeController {

    private final WatchService watches;
    private final VersionQueryService versions;
    private final MonitorRunQueryService runs;

    public ChangeController(WatchService watches, VersionQueryService versions, MonitorRunQueryService runs) {
        this.watches = watches;
        this.versions = versions;
        this.runs = runs;
    }

    @GetMapping("/versions")
    public PageResponse<Version> versions(
            @PathVariable UUID watchId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return versions.list(watches.get(watchId).sourceId(), page, size);
    }

    @GetMapping("/runs")
    public PageResponse<Run> runs(
            @PathVariable UUID watchId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return runs.list(watches.get(watchId).sourceId(), page, size);
    }
}
