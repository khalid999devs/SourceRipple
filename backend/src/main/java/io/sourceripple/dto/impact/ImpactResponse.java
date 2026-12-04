package io.sourceripple.dto.impact;

import io.sourceripple.entity.Impact;
import io.sourceripple.entity.enums.MatchConfidence;
import io.sourceripple.entity.enums.ObjectType;
import io.sourceripple.entity.enums.ReviewStatus;
import io.sourceripple.service.change.ChangeQueryService.Excerpt;
import java.time.Instant;
import java.util.UUID;

public record ImpactResponse(
        UUID impactId, UUID changeId, UUID projectId, String projectName, UUID dependencyId, UUID watchId,
        UUID sourceId, String canonicalUrl, String sectionKey, ObjectType objectType, String externalId, String displayName,
        MatchConfidence confidence, ReviewStatus reviewStatus, String reviewerNote, UUID reviewedBy,
        String reviewerName, Instant reviewedAt, Instant createdAt, Excerpt evidence) {

    public static ImpactResponse from(Impact impact, Excerpt evidence) {
        var dependency = impact.getDependency();
        var source = impact.getChangeEvent().getSource();
        var reviewer = impact.getReviewedBy();
        return new ImpactResponse(impact.getId(), impact.getChangeEvent().getId(), impact.getProject().getId(),
                impact.getProject().getName(), dependency.getId(), dependency.getWatch().getId(),
                source.getId(), source.getCanonicalUrl(), dependency.getSectionKey(), dependency.getObjectType(),
                dependency.getExternalId(), dependency.getDisplayName(), impact.getMatchConfidence(),
                impact.getReviewStatus(), impact.getReviewerNote(), reviewer == null ? null : reviewer.getId(),
                reviewer == null ? null : reviewer.getDisplayName(), impact.getReviewedAt(), impact.getCreatedAt(), evidence);
    }
}
