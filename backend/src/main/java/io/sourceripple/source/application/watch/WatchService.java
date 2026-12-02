package io.sourceripple.source.application.watch;

import io.sourceripple.identity.application.access.AccessPolicy;
import io.sourceripple.shared.api.PageResponse;
import io.sourceripple.shared.api.error.status.NotFoundException;
import io.sourceripple.source.api.dto.watch.WatchResponse;
import io.sourceripple.source.domain.model.Source;
import io.sourceripple.source.domain.model.Watch;
import io.sourceripple.source.domain.repository.WatchRepository;
import java.util.UUID;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WatchService {

    private final WatchRepository watches;
    private final AccessPolicy access;
    private final WatchScheduling scheduling;

    public WatchService(WatchRepository watches, AccessPolicy access, WatchScheduling scheduling) {
        this.watches = watches;
        this.access = access;
        this.scheduling = scheduling;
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
