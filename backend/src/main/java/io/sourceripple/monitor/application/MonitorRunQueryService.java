package io.sourceripple.monitor.application;

import io.sourceripple.monitor.domain.model.MonitorRun;
import io.sourceripple.monitor.domain.model.RunOutcome;
import io.sourceripple.monitor.domain.model.RunTrigger;
import io.sourceripple.monitor.domain.repository.MonitorRunRepository;
import io.sourceripple.shared.api.PageResponse;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class MonitorRunQueryService {

    private final MonitorRunRepository runs;

    public MonitorRunQueryService(MonitorRunRepository runs) {
        this.runs = runs;
    }

    public PageResponse<Run> list(UUID sourceId, int page, int size) {
        return PageResponse.from(
                runs.findBySourceId(sourceId, PageResponse.request(page, size, Sort.by("startedAt", "id").descending())),
                Run::from);
    }

    public record Run(
            UUID runId,
            RunTrigger trigger,
            RunOutcome outcome,
            Instant startedAt,
            Instant finishedAt,
            Integer httpStatus,
            String errorCode,
            Long durationMs,
            Long bytes) {

        private static Run from(MonitorRun run) {
            return new Run(run.getId(), run.getTrigger(), run.getOutcome(), run.getStartedAt(), run.getFinishedAt(),
                    run.getHttpStatus(), run.getErrorCode(), run.getDurationMs(), run.getBytes());
        }
    }
}
