package io.sourceripple.admin.api;

import io.sourceripple.admin.application.AdminMonitoringService;
import io.sourceripple.admin.application.AdminMonitoringService.Run;
import io.sourceripple.admin.application.AdminMonitoringService.SourceRow;
import io.sourceripple.admin.application.AdminMonitoringService.Stats;
import io.sourceripple.shared.api.PageResponse;
import io.sourceripple.source.api.dto.watch.WatchResponse;
import io.sourceripple.source.application.watch.WatchService;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Monitor runs, failing sources, stats and watch pausing for admins. Off unless
 * {@code sourceripple.features.admin-monitoring} is true.
 */
@RestController
@RequestMapping("/api/v1/admin")
@ConditionalOnProperty(name = "sourceripple.features.admin-monitoring", havingValue = "true")
public class AdminMonitoringController {

    private final AdminMonitoringService monitoring;
    private final WatchService watches;

    public AdminMonitoringController(AdminMonitoringService monitoring, WatchService watches) {
        this.monitoring = monitoring;
        this.watches = watches;
    }

    @GetMapping("/monitor-runs")
    public PageResponse<Run> monitorRuns(
            @RequestParam(required = false) String outcome,
            @RequestParam(required = false) String trigger,
            @RequestParam(required = false) UUID sourceId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return monitoring.runs(outcome, trigger, sourceId, page, size);
    }

    @GetMapping("/sources")
    public PageResponse<SourceRow> sources(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return monitoring.sources(status, page, size);
    }

    @PostMapping("/watches/{watchId}/pause")
    public WatchResponse pauseWatch(@PathVariable UUID watchId) {
        return watches.setAdminPause(watchId, true);
    }

    @PostMapping("/watches/{watchId}/resume")
    public WatchResponse resumeWatch(@PathVariable UUID watchId) {
        return watches.setAdminPause(watchId, false);
    }

    @GetMapping("/stats")
    public Stats stats() {
        return monitoring.stats();
    }
}
