package io.sourceripple.service.impact;

import io.sourceripple.dto.impact.ImpactResponse;
import io.sourceripple.dto.impact.ReviewImpactRequest;
import io.sourceripple.entity.Impact;
import io.sourceripple.entity.enums.ReviewStatus;
import io.sourceripple.exception.ConflictException;
import io.sourceripple.exception.ErrorCode;
import io.sourceripple.repository.ImpactRepository;
import io.sourceripple.repository.UserRepository;
import io.sourceripple.security.AccessPolicy;
import io.sourceripple.service.SourceRippleMetrics;
import java.time.Clock;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ImpactReviewService {

    private final ImpactRepository impacts;
    private final ImpactQueryService queries;
    private final UserRepository users;
    private final AccessPolicy access;
    private final Clock clock;
    private final SourceRippleMetrics metrics;

    public ImpactReviewService(ImpactRepository impacts, ImpactQueryService queries, UserRepository users,
            AccessPolicy access, Clock clock, SourceRippleMetrics metrics) {
        this.impacts = impacts;
        this.queries = queries;
        this.users = users;
        this.access = access;
        this.clock = clock;
        this.metrics = metrics;
    }

    @PreAuthorize("hasAnyRole('MAINTAINER','REVIEWER')")
    @Transactional
    public ImpactResponse review(UUID impactId, ReviewImpactRequest request, UUID reviewer) {
        access.requireImpactMember(impactId);
        Impact impact = impacts.findByIdForUpdate(impactId).orElseThrow(ImpactQueryService::notFound);
        String note = request.note() == null || request.note().isBlank() ? null : request.note().strip();
        validateTransition(impact.getReviewStatus(), request.status(), note);
        impact.review(request.status(), note, users.getReferenceById(reviewer), clock.instant());
        metrics.recordImpactReview(request.status().name());
        return queries.response(impact);
    }

    static void validateTransition(ReviewStatus current, ReviewStatus target, String note) {
        boolean permitted = switch (current) {
            case NEW -> target == ReviewStatus.INVESTIGATING || target == ReviewStatus.RESOLVED
                    || target == ReviewStatus.DISMISSED;
            case INVESTIGATING -> target == ReviewStatus.RESOLVED || target == ReviewStatus.DISMISSED;
            case RESOLVED, DISMISSED -> target == ReviewStatus.INVESTIGATING;
        };
        if (!permitted) {
            throw new ConflictException(ErrorCode.INVALID_TRANSITION, "That review transition is not allowed.");
        }
        if (target == ReviewStatus.DISMISSED && (note == null || note.isBlank())) {
            throw new ConflictException(ErrorCode.INVALID_TRANSITION, "Add a note when dismissing an impact.");
        }
    }
}
