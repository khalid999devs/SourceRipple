package io.sourceripple.diff.domain.model;

import io.sourceripple.source.domain.model.Source;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
@Table(name = "change_events")
public class ChangeEvent {

    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "source_id", nullable = false)
    private Source source;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "from_version_id")
    private SourceVersion fromVersion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "to_version_id")
    private SourceVersion toVersion;

    @Column(nullable = false, length = 64)
    private String fingerprint;

    @Column(name = "sections_changed", nullable = false)
    private int sectionsChanged;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    protected ChangeEvent() {}

    public ChangeEvent(
            Source source,
            SourceVersion fromVersion,
            SourceVersion toVersion,
            String fingerprint,
            int sectionsChanged,
            Instant occurredAt) {
        this.source = source;
        this.fromVersion = fromVersion;
        this.toVersion = toVersion;
        this.fingerprint = fingerprint;
        this.sectionsChanged = sectionsChanged;
        this.occurredAt = occurredAt;
    }

    public UUID getId() {
        return id;
    }

    public Source getSource() {
        return source;
    }

    public SourceVersion getFromVersion() {
        return fromVersion;
    }

    public SourceVersion getToVersion() {
        return toVersion;
    }

    public String getFingerprint() {
        return fingerprint;
    }

    public int getSectionsChanged() {
        return sectionsChanged;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }
}
