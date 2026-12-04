package io.sourceripple.service.watch;

import io.sourceripple.repository.WatchRepository;
import io.sourceripple.service.project.ProjectSummary;
import io.sourceripple.service.project.ProjectSummaryContributor;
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
