package io.sourceripple.source.application.watch;

import io.sourceripple.identity.application.access.AccessPolicy;
import io.sourceripple.shared.api.PageResponse;
import io.sourceripple.shared.api.error.status.NotFoundException;
import io.sourceripple.source.api.dto.watch.WatchResponse;
import io.sourceripple.source.domain.repository.WatchRepository;
import java.util.UUID;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WatchService {

    private final WatchRepository watches;
    private final AccessPolicy access;

    public WatchService(WatchRepository watches, AccessPolicy access) {
        this.watches = watches;
        this.access = access;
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
        return watches.findById(watchId)
                .map(WatchResponse::from)
                .orElseThrow(() -> new NotFoundException("The watch was not found."));
    }
}
