package io.sourceripple.source.domain.model;

import io.sourceripple.content.domain.SourceKind;
import io.sourceripple.workspace.domain.Organization;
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
import java.util.Objects;
import java.util.UUID;
import org.hibernate.annotations.UuidGenerator;

@Entity
@Table(name = "sources")
public class Source {

    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "organization_id", nullable = false)
    private Organization organization;

    @Column(name = "canonical_url", nullable = false, length = 2048)
    private String canonicalUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private SourceKind kind;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SourceStatus status;

    @Column(columnDefinition = "text")
    private String etag;

    @Column(name = "last_modified", columnDefinition = "text")
    private String lastModified;

    @Column(name = "check_interval_seconds")
    private Long checkIntervalSeconds;

    @Column(name = "next_check_at")
    private Instant nextCheckAt;

    @Column(name = "claimed_until")
    private Instant claimedUntil;

    @Column(name = "last_checked_at")
    private Instant lastCheckedAt;

    @Column(name = "last_success_at")
    private Instant lastSuccessAt;

    @Column(name = "consecutive_failures", nullable = false)
    private int consecutiveFailures;

    @Column(name = "last_error_code", length = 64)
    private String lastErrorCode;

    protected Source() {}

    public Source(
            Organization organization,
            String canonicalUrl,
            SourceKind kind,
            SourceStatus status,
            Long checkIntervalSeconds,
            Instant nextCheckAt) {
        this.organization = organization;
        this.canonicalUrl = canonicalUrl;
        this.kind = kind;
        this.status = status;
        this.checkIntervalSeconds = checkIntervalSeconds;
        this.nextCheckAt = nextCheckAt;
    }

    public UUID getId() {
        return id;
    }

    public Organization getOrganization() {
        return organization;
    }

    public String getCanonicalUrl() {
        return canonicalUrl;
    }

    public SourceKind getKind() {
        return kind;
    }

    public SourceStatus getStatus() {
        return status;
    }

    public String getEtag() {
        return etag;
    }

    public String getLastModified() {
        return lastModified;
    }

    public Long getCheckIntervalSeconds() {
        return checkIntervalSeconds;
    }

    public Instant getNextCheckAt() {
        return nextCheckAt;
    }

    public Instant getClaimedUntil() {
        return claimedUntil;
    }

    public Instant getLastCheckedAt() {
        return lastCheckedAt;
    }

    public Instant getLastSuccessAt() {
        return lastSuccessAt;
    }

    public int getConsecutiveFailures() {
        return consecutiveFailures;
    }

    public String getLastErrorCode() {
        return lastErrorCode;
    }

    public void claimUntil(Instant until) {
        claimedUntil = until;
    }

    public boolean holdsLease(Instant until) {
        return Objects.equals(claimedUntil, until);
    }

    public void releaseUnstarted(Instant deferUntil) {
        claimedUntil = null;
        if (status == SourceStatus.ACTIVE && nextCheckAt != null && deferUntil != null
                && deferUntil.isAfter(nextCheckAt)) {
            nextCheckAt = deferUntil;
        }
    }

    public void recordSuccess(SourceKind detectedKind, Instant checkedAt, Instant next, String etag, String lastModified) {
        if (detectedKind != null) {
            kind = detectedKind;
        }
        this.etag = etag;
        this.lastModified = lastModified;
        lastCheckedAt = checkedAt;
        lastSuccessAt = checkedAt;
        consecutiveFailures = 0;
        lastErrorCode = null;
        finishCheck(next);
    }

    public void recordFailure(Instant checkedAt, Instant next, String errorCode) {
        lastCheckedAt = checkedAt;
        consecutiveFailures++;
        lastErrorCode = errorCode;
        finishCheck(next);
    }

    private void finishCheck(Instant next) {
        claimedUntil = null;
        nextCheckAt = status == SourceStatus.ACTIVE ? next : null;
    }

    public void updateSchedule(Integer activeIntervalHours, Instant now) {
        if (activeIntervalHours == null) {
            status = SourceStatus.INACTIVE;
            checkIntervalSeconds = null;
            nextCheckAt = null;
            return;
        }

        long intervalSeconds = activeIntervalHours * 3600L;
        if (status == SourceStatus.INACTIVE || nextCheckAt == null) {
            nextCheckAt = now;
        } else if (lastErrorCode == null && lastCheckedAt != null && !Long.valueOf(intervalSeconds).equals(checkIntervalSeconds)) {
            nextCheckAt = lastCheckedAt.plusSeconds(intervalSeconds);
        }

        status = SourceStatus.ACTIVE;
        checkIntervalSeconds = intervalSeconds;
    }
}
