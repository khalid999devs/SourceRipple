package io.sourceripple.service.watch;

import io.sourceripple.dto.PageResponse;
import io.sourceripple.dto.watch.BaselineStatus;
import io.sourceripple.dto.watch.CreateWatchRequest;
import io.sourceripple.dto.watch.CreateWatchResponse;
import io.sourceripple.dto.watch.UpdateWatchRequest;
import io.sourceripple.dto.watch.WatchResponse;
import io.sourceripple.entity.Project;
import io.sourceripple.entity.Source;
import io.sourceripple.entity.Watch;
import io.sourceripple.entity.enums.SourceStatus;
import io.sourceripple.entity.enums.WatchMode;
import io.sourceripple.entity.enums.WatchStatus;
import io.sourceripple.exception.ConflictException;
import io.sourceripple.exception.ErrorCode;
import io.sourceripple.exception.NotFoundException;
import io.sourceripple.repository.ProjectRepository;
import io.sourceripple.repository.WatchRepository;
import io.sourceripple.security.AccessPolicy;
import io.sourceripple.service.fetch.UrlCanonicalizer;
import io.sourceripple.service.monitor.MonitorService;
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
    private final MonitorService monitor;
    private final UrlCanonicalizer canonicalizer;

    public WatchService(WatchRepository watches, AccessPolicy access, WatchScheduling scheduling,
            ProjectRepository projects, WatchInputRules inputRules, SourceCapacity capacity,
            WatchCreationStore creation, MonitorService monitor, UrlCanonicalizer canonicalizer) {
        this.watches = watches;
        this.access = access;
        this.scheduling = scheduling;
        this.projects = projects;
        this.inputRules = inputRules;
        this.capacity = capacity;
        this.creation = creation;
        this.monitor = monitor;
        this.canonicalizer = canonicalizer;
    }

    @PreAuthorize("hasRole('MAINTAINER')")
    @Transactional(propagation = Propagation.NEVER)
    public CreateWatchResponse create(UUID projectId, CreateWatchRequest request, UUID userId) {
        access.requireProjectMember(projectId);
        String url = canonicalizer.canonicalize(request.url()).value();
        WatchCreationStore.Created created = creation.create(projectId, userId, url, request);
        BaselineStatus baseline = monitor.runBaseline(created.sourceId());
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

    // Called by ProjectService inside its archive transaction.
    @Transactional
    public void pauseWatchesOfArchivedProject(UUID projectId) {
        for (UUID sourceId : watches.findSourceIds(projectId)) {
            Source source = scheduling.lockSource(sourceId);
            watches.findByProjectIdAndSourceId(projectId, sourceId).ifPresent(Watch::pauseForProjectArchive);
            scheduling.refresh(source);
        }
    }

    private static NotFoundException watchNotFound() {
        return new NotFoundException("The watch was not found.");
    }
}
