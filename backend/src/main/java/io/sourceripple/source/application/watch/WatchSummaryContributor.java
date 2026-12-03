package io.sourceripple.source.application.watch;

import io.sourceripple.source.domain.repository.WatchRepository;
import io.sourceripple.workspace.application.project.ProjectSummary;
import io.sourceripple.workspace.application.project.ProjectSummaryContributor;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class WatchSummaryContributor implements ProjectSummaryContributor {

    private final WatchRepository watches;

    public WatchSummaryContributor(WatchRepository watches) {
        this.watches = watches;
    }

    @Override
    public void contribute(UUID projectId, ProjectSummary summary) {
        var watchSummary = watches.summarize(projectId);
        summary.setWatchCount(watchSummary.getWatchCount());
        summary.setFailingSources(watchSummary.getFailingSources());
        summary.setLastCheckAt(watchSummary.getLastCheckAt());
    }
}
