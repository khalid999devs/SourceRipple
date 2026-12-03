package io.sourceripple.admin.api;

import io.sourceripple.admin.api.dto.AdminUserResponse;
import io.sourceripple.admin.api.dto.DemoFixtureResponse;
import io.sourceripple.admin.api.dto.ReplaceRolesRequest;
import io.sourceripple.admin.api.dto.UpdateDemoFixtureRequest;
import io.sourceripple.admin.api.dto.UpdateUserRequest;
import io.sourceripple.admin.application.AdminMonitoringService;
import io.sourceripple.admin.application.AdminMonitoringService.Run;
import io.sourceripple.admin.application.AdminMonitoringService.SourceRow;
import io.sourceripple.admin.application.AdminMonitoringService.Stats;
import io.sourceripple.admin.application.AdminUserService;
import io.sourceripple.demo.application.DemoFixtureService;
import io.sourceripple.identity.application.access.AuthenticatedUser;
import io.sourceripple.shared.api.PageResponse;
import io.sourceripple.shared.api.error.status.NotFoundException;
import io.sourceripple.source.api.dto.watch.WatchResponse;
import io.sourceripple.source.application.watch.WatchService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {

    private final AdminUserService adminUsers;
    private final AdminMonitoringService monitoring;
    private final WatchService watches;
    private final ObjectProvider<DemoFixtureService> demoFixtures;

    public AdminController(AdminUserService adminUsers, AdminMonitoringService monitoring, WatchService watches,
            ObjectProvider<DemoFixtureService> demoFixtures) {
        this.adminUsers = adminUsers;
        this.monitoring = monitoring;
        this.watches = watches;
        this.demoFixtures = demoFixtures;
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

    @GetMapping("/users")
    public PageResponse<AdminUserResponse> listUsers(
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return adminUsers.list(q, page, size);
    }

    @PatchMapping("/users/{userId}")
    public AdminUserResponse updateUser(@PathVariable UUID userId, @Valid @RequestBody UpdateUserRequest request) {
        return adminUsers.update(userId, request);
    }

    @PutMapping("/users/{userId}/roles")
    public AdminUserResponse replaceRoles(
            @PathVariable UUID userId,
            @Valid @RequestBody ReplaceRolesRequest request,
            @AuthenticationPrincipal AuthenticatedUser admin) {
        return adminUsers.replaceRoles(userId, request, admin.getId());
    }

    @GetMapping("/demo/fixture")
    public DemoFixtureResponse demoFixture() {
        return new DemoFixtureResponse(requireDemoFixtures().currentVersion());
    }

    @PutMapping("/demo/fixture")
    public DemoFixtureResponse updateDemoFixture(@Valid @RequestBody UpdateDemoFixtureRequest request) {
        return new DemoFixtureResponse(requireDemoFixtures().setVersion(request.version()));
    }

    private DemoFixtureService requireDemoFixtures() {
        DemoFixtureService service = demoFixtures.getIfAvailable();
        if (service == null) {
            throw new NotFoundException("The demo kit is disabled.");
        }
        return service;
    }
}
