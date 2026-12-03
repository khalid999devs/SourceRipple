package io.sourceripple.impact.domain.model;

import io.sourceripple.diff.domain.model.ChangeEvent;
import io.sourceripple.identity.domain.User;
import io.sourceripple.workspace.domain.Project;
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
@Table(name = "impacts")
public class Impact {

    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "change_event_id", nullable = false)
    private ChangeEvent changeEvent;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "dependency_id", nullable = false)
    private Dependency dependency;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @Enumerated(EnumType.STRING)
    @Column(name = "match_confidence", nullable = false, length = 20)
    private MatchConfidence matchConfidence;

    @Enumerated(EnumType.STRING)
    @Column(name = "review_status", nullable = false, length = 20)
    private ReviewStatus reviewStatus = ReviewStatus.NEW;

    @Column(name = "reviewer_note", length = 2000)
    private String reviewerNote;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by")
    private User reviewedBy;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Impact() {}

    public Impact(
            ChangeEvent changeEvent,
            Dependency dependency,
            Project project,
            MatchConfidence matchConfidence,
            Instant createdAt) {
        this.changeEvent = changeEvent;
        this.dependency = dependency;
        this.project = project;
        this.matchConfidence = matchConfidence;
        this.createdAt = createdAt;
    }

    public UUID getId() {
        return id;
    }

    public ChangeEvent getChangeEvent() {
        return changeEvent;
    }

    public Dependency getDependency() {
        return dependency;
    }

    public Project getProject() {
        return project;
    }

    public MatchConfidence getMatchConfidence() {
        return matchConfidence;
    }

    public ReviewStatus getReviewStatus() {
        return reviewStatus;
    }

    public String getReviewerNote() {
        return reviewerNote;
    }

    public User getReviewedBy() {
        return reviewedBy;
    }

    public Instant getReviewedAt() {
        return reviewedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void review(ReviewStatus status, String note, User reviewer, Instant at) {
        reviewStatus = status;
        reviewerNote = note;
        reviewedBy = reviewer;
        reviewedAt = at;
    }
}
