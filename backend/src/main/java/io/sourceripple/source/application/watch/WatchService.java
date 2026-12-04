package io.sourceripple.source.application.watch;

import io.sourceripple.identity.application.access.AccessPolicy;
import io.sourceripple.shared.api.ErrorCode;
import io.sourceripple.shared.api.PageResponse;
import io.sourceripple.shared.api.error.status.ConflictException;
import io.sourceripple.shared.api.error.status.NotFoundException;
import io.sourceripple.source.api.dto.watch.CreateWatchRequest;
import io.sourceripple.source.api.dto.watch.CreateWatchResponse;
import io.sourceripple.source.api.dto.watch.UpdateWatchRequest;
import io.sourceripple.source.api.dto.watch.WatchResponse;
import io.sourceripple.source.application.watch.create.WatchCreationStore;
import io.sourceripple.source.application.watch.policy.SourceCapacity;
import io.sourceripple.source.application.watch.policy.WatchInputRules;
import io.sourceripple.source.domain.UrlCanonicalizer;
import io.sourceripple.source.domain.model.Source;
import io.sourceripple.source.domain.model.SourceStatus;
import io.sourceripple.source.domain.model.Watch;
import io.sourceripple.source.domain.model.WatchMode;
import io.sourceripple.source.domain.model.WatchStatus;
import io.sourceripple.source.domain.repository.WatchRepository;
import io.sourceripple.workspace.domain.Project;
import io.sourceripple.workspace.domain.ProjectRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WatchService {

    private final WatchRepository watches;
    private final AccessPolicy access;
    private final WatchScheduling scheduling;
    private final ProjectRepository projects;
    private final WatchInputRules inputRules;
    private final SourceCapacity capacity;
    private final WatchCreationStore creation;
    private final BaselineRunner baselineRunner;
    private final UrlCanonicalizer canonicalizer;

    public WatchService(WatchRepository watches, AccessPolicy access, WatchScheduling scheduling,
            ProjectRepository projects, WatchInputRules inputRules, SourceCapacity capacity,
            WatchCreationStore creation, BaselineRunner baselineRunner, UrlCanonicalizer canonicalizer) {
        this.watches = watches;
        this.access = access;
        this.scheduling = scheduling;
        this.projects = projects;
        this.inputRules = inputRules;
        this.capacity = capacity;
        this.creation = creation;
        this.baselineRunner = baselineRunner;
        this.canonicalizer = canonicalizer;
    }

    @PreAuthorize("hasRole('MAINTAINER')")
    @Transactional(propagation = Propagation.NEVER)
    public CreateWatchResponse create(UUID projectId, CreateWatchRequest request, UUID userId) {
        access.requireProjectMember(projectId);
        String url = canonicalizer.canonicalize(request.url()).value();
        WatchCreationStore.Created created = creation.create(projectId, userId, url, request);
        BaselineRunner.Status baseline = baselineRunner.runBaseline(created.sourceId());
        return creation.response(created, baseline);
    }

    @Transactional(readOnly = true)
    public PageResponse<WatchResponse> list(UUID projectId, int page, int size) {
        access.requireProjectMember(projectId);
        return PageResponse.from(
                watches.findByProjectId(projectId, PageResponse.request(page, size, Sort.by("createdAt", "id").descending())),
                WatchResponse::from);
    }

    @Transactional(readOnly = true)
    public WatchResponse get(UUID watchId) {
        access.requireWatchMember(watchId);
        return WatchResponse.from(watches.findById(watchId).orElseThrow(WatchService::watchNotFound));
    }

    @PreAuthorize("hasRole('MAINTAINER')")
    @Transactional(readOnly = true)
    public UUID requireManualSource(UUID watchId) {
        access.requireWatchMember(watchId);
        return watches.findSourceIdById(watchId).orElseThrow(WatchService::watchNotFound);
    }

    @PreAuthorize("hasRole('MAINTAINER')")
    @Transactional
    public WatchResponse update(UUID watchId, UpdateWatchRequest request) {
        access.requireWatchMember(watchId);
        UUID projectId = watches.findProjectIdById(watchId).orElseThrow(WatchService::watchNotFound);
        Project project = projects.findByIdForUpdate(projectId).orElseThrow(WatchService::watchNotFound);
        if (request.status() == WatchStatus.ACTIVE) {
            capacity.lock();
        }
        UUID sourceId = watches.findSourceIdById(watchId).orElseThrow(WatchService::watchNotFound);
        Source source = scheduling.lockSource(sourceId);
        Watch watch = watches.findById(watchId).orElseThrow(WatchService::watchNotFound);

        WatchStatus status = requestedStatus(watch, project, request.status());
        if (status == WatchStatus.ACTIVE && watch.getStatus() != status && source.getStatus() != SourceStatus.ACTIVE) {
            capacity.requireSlot();
        }
        WatchMode mode = request.mode() == null ? watch.getMode() : request.mode();
        List<String> keys = request.sectionKeys() == null ? watch.getSectionKeys() : request.sectionKeys();
        int hours = request.intervalHours() == null ? watch.getIntervalHours() : inputRules.interval(request.intervalHours());
        boolean notify = request.notifyOnChange() == null ? watch.isNotifyOnChange() : request.notifyOnChange();
        String name = request.name() == null ? watch.getName() : request.name().strip();
        watch.update(name == null || name.isEmpty() ? null : name, mode, inputRules.sections(mode, keys),
                hours, notify, status);
        scheduling.refresh(source);

        return WatchResponse.from(watch);
    }

    private static WatchStatus requestedStatus(Watch watch, Project project, WatchStatus requested) {
        if (requested == null) {
            return watch.getStatus();
        }
        if (requested != WatchStatus.ACTIVE && requested != WatchStatus.PAUSED) {
            throw new ConflictException(ErrorCode.INVALID_TRANSITION, "A watch can only be activated or paused.");
        }
        if (watch.getStatus() == WatchStatus.PAUSED_BY_ADMIN
                || requested == WatchStatus.ACTIVE && project.getArchivedAt() != null) {
            throw new ConflictException(ErrorCode.INVALID_TRANSITION, "This watch cannot be resumed or paused.");
        }
        return requested;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public WatchResponse setAdminPause(UUID watchId, boolean paused) {
        UUID sourceId = watches.findSourceIdById(watchId).orElseThrow(WatchService::watchNotFound);
        Source source = scheduling.lockSource(sourceId);
        Watch watch = watches.findById(watchId).orElseThrow(WatchService::watchNotFound);
        if (paused) {
            watch.pauseByAdmin();
        } else if (watch.getStatus() != WatchStatus.PAUSED_BY_ADMIN) {
            throw new ConflictException(ErrorCode.INVALID_TRANSITION, "Only an admin-paused watch can be resumed here.");
        } else {
            watch.resumeByAdmin(watch.getProject().getArchivedAt() != null);
        }
        scheduling.refresh(source);
        return WatchResponse.from(watch);
    }

    @PreAuthorize("hasRole('MAINTAINER')")
    @Transactional
    public void delete(UUID watchId) {
        access.requireWatchMember(watchId);
        UUID sourceId = watches.findSourceIdById(watchId).orElseThrow(WatchService::watchNotFound);
        Source source = scheduling.lockSource(sourceId);
        Watch watch = watches.findById(watchId).orElseThrow(WatchService::watchNotFound);

        watches.delete(watch);
        scheduling.refresh(source);
    }

    private static NotFoundException watchNotFound() {
        return new NotFoundException("The watch was not found.");
    }
}
