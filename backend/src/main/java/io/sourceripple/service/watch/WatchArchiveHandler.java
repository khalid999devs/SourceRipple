package io.sourceripple.service.watch;

import io.sourceripple.entity.Source;
import io.sourceripple.entity.Watch;
import io.sourceripple.repository.WatchRepository;
import io.sourceripple.service.project.ProjectArchiveListener;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
class WatchArchiveHandler implements ProjectArchiveListener {

    private final WatchRepository watches;
    private final WatchScheduling scheduling;

    WatchArchiveHandler(WatchRepository watches, WatchScheduling scheduling) {
        this.watches = watches;
        this.scheduling = scheduling;
    }

    @Override
    public void onArchived(UUID projectId) {
        for (UUID sourceId : watches.findSourceIds(projectId)) {
            Source source = scheduling.lockSource(sourceId);
            watches.findByProjectIdAndSourceId(projectId, sourceId).ifPresent(Watch::pauseForProjectArchive);
            scheduling.refresh(source);
        }
    }
}
