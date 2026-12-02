package io.sourceripple.source.application.watch;

import io.sourceripple.shared.api.error.status.NotFoundException;
import io.sourceripple.source.domain.model.Source;
import io.sourceripple.source.domain.model.WatchStatus;
import io.sourceripple.source.domain.repository.SourceRepository;
import io.sourceripple.source.domain.repository.WatchRepository;
import java.time.Clock;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
class WatchScheduling {

    private final SourceRepository sources;
    private final WatchRepository watches;
    private final Clock clock;

    WatchScheduling(SourceRepository sources, WatchRepository watches, Clock clock) {
        this.sources = sources;
        this.watches = watches;
        this.clock = clock;
    }

    Source lockSource(UUID sourceId) {
        return sources.findByIdForUpdate(sourceId)
                .orElseThrow(() -> new NotFoundException("The source was not found."));
    }

    void refresh(Source source) {
        Integer interval = watches.findMinimumInterval(source.getId(), WatchStatus.ACTIVE).orElse(null);
        source.updateSchedule(interval, clock.instant());
    }
}
