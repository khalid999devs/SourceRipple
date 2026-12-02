package io.sourceripple.source.application.watch;

import io.sourceripple.source.domain.model.Source;
import io.sourceripple.source.domain.model.Watch;
import io.sourceripple.source.domain.model.WatchStatus;
import io.sourceripple.source.domain.repository.WatchRepository;
import io.sourceripple.workspace.application.project.ProjectArchiveListener;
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
        for (UUID sourceId : watches.findSourceIds(projectId, WatchStatus.ACTIVE)) {
            Source source = scheduling.lockSource(sourceId);
            watches.findByProjectIdAndSourceId(projectId, sourceId).ifPresent(Watch::pauseForProjectArchive);
            scheduling.refresh(source);
        }
    }
}
