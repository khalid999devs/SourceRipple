package io.sourceripple.service.watch;

import io.sourceripple.config.SourceRippleProperties;
import io.sourceripple.dto.watch.BaselineStatus;
import io.sourceripple.dto.watch.CreateWatchRequest;
import io.sourceripple.dto.watch.CreateWatchResponse;
import io.sourceripple.entity.Project;
import io.sourceripple.entity.Source;
import io.sourceripple.entity.Watch;
import io.sourceripple.entity.enums.SourceKind;
import io.sourceripple.entity.enums.SourceStatus;
import io.sourceripple.entity.enums.WatchStatus;
import io.sourceripple.exception.ConflictException;
import io.sourceripple.exception.ErrorCode;
import io.sourceripple.exception.NotFoundException;
import io.sourceripple.repository.ProjectRepository;
import io.sourceripple.repository.SourceRepository;
import io.sourceripple.repository.UserRepository;
import io.sourceripple.repository.WatchRepository;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class WatchCreationStore {

    private final ProjectRepository projects;
    private final UserRepository users;
    private final SourceRepository sources;
    private final WatchRepository watches;
    private final WatchInputRules inputRules;
    private final SourceCapacity capacity;
    private final SourceRippleProperties.Watches limits;
    private final Clock clock;

    public WatchCreationStore(ProjectRepository projects, UserRepository users, SourceRepository sources,
            WatchRepository watches, WatchInputRules inputRules, SourceCapacity capacity,
            SourceRippleProperties properties, Clock clock) {
        this.projects = projects;
        this.users = users;
        this.sources = sources;
        this.watches = watches;
        this.inputRules = inputRules;
        this.capacity = capacity;
        this.limits = properties.watches();
        this.clock = clock;
    }

    @Transactional
    public Created create(UUID projectId, UUID userId, String url, CreateWatchRequest request) {
        int interval = inputRules.interval(request.intervalHours());
        List<String> keys = inputRules.sections(request.mode(), request.sectionKeys());
        Project project = projects.findByIdForUpdate(projectId)
                .orElseThrow(() -> new NotFoundException("The project was not found."));
        if (project.getArchivedAt() != null) {
            throw new ConflictException(ErrorCode.INVALID_TRANSITION, "An archived project cannot add watches.");
        }

        capacity.lock();

        UUID organizationId = project.getOrganization().getId();
        Source source = sources.findIdByOrganizationAndCanonicalUrl(organizationId, url)
                .flatMap(sources::findByIdForUpdate)
                .orElse(null);
        if (source != null && watches.existsByProjectIdAndSourceId(projectId, source.getId())) {
            throw new ConflictException(ErrorCode.DUPLICATE_WATCH, "This project already watches the source.");
        }

        requireWatchQuota(projectId, organizationId);
        if (source == null || source.getStatus() != SourceStatus.ACTIVE) {
            capacity.requireSlot();
        }

        boolean newSource = source == null;
        if (newSource) {
            source = sources.save(new Source(project.getOrganization(), url, SourceKind.HTML,
                    SourceStatus.INACTIVE, null, null));
        }

        String name = request.name() == null || request.name().isBlank() ? null : request.name().strip();
        Watch watch = watches.save(new Watch(project, source, name, request.mode(), keys, interval,
                !Boolean.FALSE.equals(request.notifyOnChange()), WatchStatus.ACTIVE, users.getReferenceById(userId),
                clock.instant()));
        int minimum = watches.findMinimumInterval(source.getId(), WatchStatus.ACTIVE).orElseThrow();
        source.updateSchedule(minimum, newSource ? clock.instant().plusSeconds(15) : clock.instant());
        return new Created(watch.getId(), source.getId());
    }

    @Transactional(readOnly = true)
    public CreateWatchResponse response(Created created, BaselineStatus baseline) {
        Watch watch = watches.findById(created.watchId())
                .orElseThrow(() -> new NotFoundException("The watch was not found."));
        return new CreateWatchResponse(watch.getId(), created.sourceId(), watch.getStatus(),
                baseline, watch.getSource().getNextCheckAt());
    }

    private void requireWatchQuota(UUID projectId, UUID organizationId) {
        if (watches.countByProjectId(projectId) >= limits.maxPerProject()) {
            throw new ConflictException(ErrorCode.QUOTA_EXCEEDED, "The project watch limit has been reached.");
        }
        if (watches.countByProjectOrganizationId(organizationId) >= limits.maxPerOrganization()) {
            throw new ConflictException(ErrorCode.QUOTA_EXCEEDED, "The organization watch limit has been reached.");
        }
    }

    public record Created(UUID watchId, UUID sourceId) {}
}
