package io.sourceripple.dto.watch;

import io.sourceripple.entity.MonitorRun;
import io.sourceripple.entity.enums.RunOutcome;
import io.sourceripple.entity.enums.RunTrigger;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;

@Schema(name = "Run")
public record MonitorRunResponse(
        UUID runId,
        RunTrigger trigger,
        RunOutcome outcome,
        Instant startedAt,
        Instant finishedAt,
        Integer httpStatus,
        String errorCode,
        Long durationMs,
        Long bytes) {

    public static MonitorRunResponse from(MonitorRun run) {
        return new MonitorRunResponse(
                run.getId(),
                run.getTrigger(),
                run.getOutcome(),
                run.getStartedAt(),
                run.getFinishedAt(),
                run.getHttpStatus(),
                run.getErrorCode(),
                run.getDurationMs(),
                run.getBytes());
    }
}
