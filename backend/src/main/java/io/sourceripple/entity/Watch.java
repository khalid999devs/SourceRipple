package io.sourceripple.entity;

import io.sourceripple.entity.enums.WatchMode;
import io.sourceripple.entity.enums.WatchStatus;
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
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UuidGenerator;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "watches")
public class Watch {

    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "source_id", nullable = false)
    private Source source;

    @Column(length = 200)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private WatchMode mode;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "section_keys", nullable = false, columnDefinition = "jsonb")
    private List<String> sectionKeys = List.of();

    @Column(name = "interval_hours", nullable = false)
    private int intervalHours;

    @Column(name = "notify_on_change", nullable = false)
    private boolean notifyOnChange;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private WatchStatus status;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by", nullable = false)
    private User createdBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Watch() {}

    public Watch(
            Project project,
            Source source,
            String name,
            WatchMode mode,
            List<String> sectionKeys,
            int intervalHours,
            boolean notifyOnChange,
            WatchStatus status,
            User createdBy,
            Instant createdAt) {
        this.project = project;
        this.source = source;
        this.name = name;
        this.mode = mode;
        this.sectionKeys = List.copyOf(sectionKeys);
        this.intervalHours = intervalHours;
        this.notifyOnChange = notifyOnChange;
        this.status = status;
        this.createdBy = createdBy;
        this.createdAt = createdAt;
    }

    public UUID getId() {
        return id;
    }

    public Project getProject() {
        return project;
    }

    public Source getSource() {
        return source;
    }

    public String getName() {
        return name;
    }

    public WatchMode getMode() {
        return mode;
    }

    public List<String> getSectionKeys() {
        return List.copyOf(sectionKeys);
    }

    public int getIntervalHours() {
        return intervalHours;
    }

    public boolean isNotifyOnChange() {
        return notifyOnChange;
    }

    public WatchStatus getStatus() {
        return status;
    }

    public void update(
            String name, WatchMode mode, List<String> sectionKeys, int intervalHours,
            boolean notifyOnChange, WatchStatus status) {
        this.name = name;
        this.mode = mode;
        this.sectionKeys = List.copyOf(sectionKeys);
        this.intervalHours = intervalHours;
        this.notifyOnChange = notifyOnChange;
        this.status = status;
    }

    // Replaces renamed section keys with their new keys, keeping the order and dropping repeats.
    public void followSections(Map<String, String> renames) {
        List<String> next = sectionKeys.stream().map(key -> renames.getOrDefault(key, key)).distinct().toList();
        if (!next.equals(sectionKeys)) {
            this.sectionKeys = next;
        }
    }

    public void pauseForProjectArchive() {
        if (status == WatchStatus.ACTIVE) {
            status = WatchStatus.PAUSED;
        }
    }

    public void markCheckFailed(boolean unsupported) {
        if (status == WatchStatus.ACTIVE) {
            status = unsupported ? WatchStatus.UNSUPPORTED : WatchStatus.ERROR;
        }
    }

    public void recoverAfterCheck() {
        if (status == WatchStatus.ERROR) {
            status = WatchStatus.ACTIVE;
        }
    }

    public User getCreatedBy() {
        return createdBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
