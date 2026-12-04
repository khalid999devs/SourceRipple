package io.sourceripple.service.watch;

import io.sourceripple.entity.Source;
import io.sourceripple.entity.enums.WatchStatus;
import io.sourceripple.exception.NotFoundException;
import io.sourceripple.repository.SourceRepository;
import io.sourceripple.repository.WatchRepository;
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
