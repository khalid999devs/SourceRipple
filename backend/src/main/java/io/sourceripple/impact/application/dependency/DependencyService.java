package io.sourceripple.impact.application.dependency;

import io.sourceripple.diff.application.VersionQueryService;
import io.sourceripple.identity.application.access.AccessPolicy;
import io.sourceripple.impact.api.dto.dependency.DependencyRequest;
import io.sourceripple.impact.api.dto.dependency.DependencyResponse;
import io.sourceripple.impact.domain.model.Dependency;
import io.sourceripple.impact.domain.repository.DependencyRepository;
import io.sourceripple.shared.api.ErrorCode;
import io.sourceripple.shared.api.PageResponse;
import io.sourceripple.shared.api.error.status.BadRequestException;
import io.sourceripple.shared.api.error.status.ConflictException;
import io.sourceripple.shared.api.error.status.NotFoundException;
import io.sourceripple.shared.api.error.status.UnprocessableException;
import io.sourceripple.source.domain.model.Watch;
import io.sourceripple.source.domain.repository.WatchRepository;
import java.time.Clock;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

@Service
public class DependencyService {

    private static final int MAX_METADATA_BYTES = 4096;
    private static final String UNIQUE_DEPENDENCY = "uq_dependencies_watch_section_external";

    private final DependencyRepository dependencies;
    private final WatchRepository watches;
    private final VersionQueryService versions;
    private final AccessPolicy access;
    private final JsonMapper json;
    private final Clock clock;

    public DependencyService(DependencyRepository dependencies, WatchRepository watches,
            VersionQueryService versions, AccessPolicy access, JsonMapper json, Clock clock) {
        this.dependencies = dependencies;
        this.watches = watches;
        this.versions = versions;
        this.access = access;
        this.json = json;
        this.clock = clock;
    }

    @PreAuthorize("hasRole('MAINTAINER')")
    @Transactional
    public DependencyResponse create(UUID projectId, DependencyRequest request) {
        access.requireProjectMember(projectId);
        if (request.watchId() == null) {
            throw new BadRequestException(ErrorCode.VALIDATION_FAILED, "Choose a watch.");
        }
        Watch watch = watches.findInProjectForUpdate(projectId, request.watchId())
                .orElseThrow(() -> new NotFoundException("The watch was not found in this project."));

        validate(watch, request, null);
        Dependency dependency = new Dependency(watch, request.sectionKey(), request.objectType(), request.externalId().strip(),
                request.displayName().strip(), trimmed(request.description()), request.metadata(),
                !Boolean.FALSE.equals(request.active()), clock.instant());
        return persist(dependency);
    }

    @Transactional(readOnly = true)
    public PageResponse<DependencyResponse> list(UUID projectId, int page, int size) {
        access.requireProjectMember(projectId);
        return PageResponse.from(
                dependencies.findByWatchProjectId(projectId,
                        PageResponse.request(page, size, Sort.by("createdAt", "id").descending())),
                DependencyResponse::from);
    }

    @Transactional(readOnly = true)
    public DependencyResponse get(UUID dependencyId) {
        access.requireDependencyMember(dependencyId);
        return DependencyResponse.from(dependencies.findById(dependencyId).orElseThrow(DependencyService::notFound));
    }

    @PreAuthorize("hasRole('MAINTAINER')")
    @Transactional
    public DependencyResponse update(UUID dependencyId, DependencyRequest request) {
        access.requireDependencyMember(dependencyId);
        Dependency dependency = dependencies.findByIdForUpdate(dependencyId).orElseThrow(DependencyService::notFound);
        Watch watch = dependency.getWatch();
        if (request.watchId() != null && !request.watchId().equals(watch.getId())) {
            throw new ConflictException(ErrorCode.INVALID_TRANSITION, "A dependency cannot be moved to another watch.");
        }
        validate(watch, request, dependencyId);
        boolean active = request.active() == null ? dependency.isActive() : request.active();
        dependency.update(request.sectionKey(), request.objectType(), request.externalId().strip(),
                request.displayName().strip(), trimmed(request.description()), request.metadata(), active);
        return persist(dependency);
    }

    @PreAuthorize("hasRole('MAINTAINER')")
    @Transactional
    public void delete(UUID dependencyId) {
        access.requireDependencyMember(dependencyId);
        dependencies.delete(dependencies.findByIdForUpdate(dependencyId).orElseThrow(DependencyService::notFound));
    }

    private void validate(Watch watch, DependencyRequest request, UUID excludedId) {
        if (request.metadata() != null && json.writeValueAsBytes(request.metadata()).length > MAX_METADATA_BYTES) {
            throw new BadRequestException(ErrorCode.VALIDATION_FAILED, "Metadata must fit in 4 KB.");
        }
        String section = request.sectionKey();
        if (section != null && !versions.hasLatestSection(watch.getSource().getId(), section)) {
            throw new UnprocessableException(ErrorCode.SECTION_NOT_FOUND, "The section was not found in the latest version.");
        }
        if (dependencies.duplicate(watch.getId(), section, request.externalId().strip(), excludedId)) {
            throw duplicate();
        }
    }

    private DependencyResponse persist(Dependency dependency) {
        try {
            return DependencyResponse.from(dependencies.saveAndFlush(dependency));
        } catch (DataIntegrityViolationException failure) {
            if (failure.getCause() instanceof org.hibernate.exception.ConstraintViolationException constraint
                    && UNIQUE_DEPENDENCY.equals(constraint.getConstraintName())) {
                throw duplicate();
            }
            throw failure;
        }
    }

    private static ConflictException duplicate() {
        return new ConflictException(ErrorCode.INVALID_TRANSITION, "This dependency already exists on the watch and section.");
    }

    private static NotFoundException notFound() {
        return new NotFoundException("The dependency was not found.");
    }

    private static String trimmed(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }
}
