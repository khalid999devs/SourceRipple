package io.sourceripple.entity;

import io.sourceripple.entity.enums.RunOutcome;
import io.sourceripple.entity.enums.RunTrigger;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.UuidGenerator;

@Entity
@Table(name = "monitor_runs")
public class MonitorRun {

    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "source_id", nullable = false)
    private Source source;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RunTrigger trigger;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "finished_at")
    private Instant finishedAt;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private RunOutcome outcome;

    @Column(name = "http_status")
    private Integer httpStatus;

    @Column(name = "error_code", length = 64)
    private String errorCode;

    @Column(name = "duration_ms")
    private Long durationMs;

    private Long bytes;

    protected MonitorRun() {}

    public MonitorRun(Source source, RunTrigger trigger, Instant startedAt) {
        this.source = source;
        this.trigger = trigger;
        this.startedAt = startedAt;
    }

    public void finish(
            Instant finishedAt,
            RunOutcome outcome,
            Integer httpStatus,
            String errorCode,
            long durationMs,
            Long bytes) {
        this.finishedAt = finishedAt;
        this.outcome = outcome;
        this.httpStatus = httpStatus;
        this.errorCode = errorCode;
        this.durationMs = durationMs;
        this.bytes = bytes;
    }

    public UUID getId() {
        return id;
    }

    public Source getSource() {
        return source;
    }

    public RunTrigger getTrigger() {
        return trigger;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getFinishedAt() {
        return finishedAt;
    }

    public RunOutcome getOutcome() {
        return outcome;
    }

    public Integer getHttpStatus() {
        return httpStatus;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public Long getDurationMs() {
        return durationMs;
    }

    public Long getBytes() {
        return bytes;
    }
}
