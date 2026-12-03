package io.sourceripple.impact.application.triage;

import io.sourceripple.diff.application.ChangeQueryService;
import io.sourceripple.diff.application.ChangeQueryService.Excerpt;
import io.sourceripple.identity.application.access.AccessPolicy;
import io.sourceripple.impact.api.dto.triage.ImpactResponse;
import io.sourceripple.impact.domain.model.Impact;
import io.sourceripple.impact.domain.model.MatchConfidence;
import io.sourceripple.impact.domain.model.ReviewStatus;
import io.sourceripple.impact.domain.repository.ImpactRepository;
import io.sourceripple.shared.api.ErrorCode;
import io.sourceripple.shared.api.PageResponse;
import io.sourceripple.shared.api.error.status.BadRequestException;
import io.sourceripple.shared.api.error.status.NotFoundException;
import jakarta.persistence.criteria.Predicate;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ImpactQueryService {

    private final ImpactRepository impacts;
    private final ChangeQueryService changes;
    private final AccessPolicy access;

    public ImpactQueryService(ImpactRepository impacts, ChangeQueryService changes, AccessPolicy access) {
        this.impacts = impacts;
        this.changes = changes;
        this.access = access;
    }

    public PageResponse<ImpactResponse> list(UUID projectId, Filters filters, int page, int size) {
        access.requireProjectMember(projectId);
        if (filters.from() != null && filters.to() != null && filters.from().isAfter(filters.to())) {
            throw new BadRequestException(ErrorCode.VALIDATION_FAILED, "The date range start must precede its end.");
        }
        var result = impacts.findAll(specification(projectId, filters),
                PageResponse.request(page, size, Sort.by("createdAt", "id").descending()));
        Map<UUID, List<Excerpt>> evidence = excerpts(result.getContent());
        return PageResponse.from(result, impact -> response(impact, evidence));
    }

    public ImpactResponse get(UUID impactId) {
        access.requireImpactMember(impactId);
        return response(impacts.findById(impactId).orElseThrow(ImpactQueryService::notFound));
    }

    public List<ImpactResponse> forChange(UUID changeId) {
        access.requireChangeMember(changeId);
        var keyProject = access.keyProject();
        List<Impact> result = impacts.findByChangeEventIdOrderById(changeId).stream()
                .filter(impact -> keyProject.map(project -> project.equals(impact.getProject().getId())).orElse(true))
                .toList();
        Map<UUID, List<Excerpt>> evidence = excerpts(result);
        return result.stream().map(impact -> response(impact, evidence)).toList();
    }

    ImpactResponse response(Impact impact) {
        return response(impact, excerpts(List.of(impact)));
    }

    private Map<UUID, List<Excerpt>> excerpts(List<Impact> values) {
        return changes.excerpts(values.stream().map(impact -> impact.getChangeEvent().getId()).distinct().toList());
    }

    private static ImpactResponse response(Impact impact, Map<UUID, List<Excerpt>> evidence) {
        List<Excerpt> candidates = evidence.getOrDefault(impact.getChangeEvent().getId(), List.of());
        String section = impact.getDependency().getSectionKey();
        Excerpt excerpt = candidates.stream().filter(item -> section == null || section.equals(item.key()))
                .findFirst().orElse(null);
        return ImpactResponse.from(impact, excerpt);
    }

    private static Specification<Impact> specification(UUID projectId, Filters filters) {
        return (root, query, criteria) -> {
            List<Predicate> conditions = new ArrayList<>();
            conditions.add(criteria.equal(root.get("project").get("id"), projectId));
            if (filters.status() != null) {
                conditions.add(criteria.equal(root.get("reviewStatus"), filters.status()));
            }
            if (filters.confidence() != null) {
                conditions.add(criteria.equal(root.get("matchConfidence"), filters.confidence()));
            }
            if (filters.sourceId() != null) {
                conditions.add(criteria.equal(root.get("changeEvent").get("source").get("id"), filters.sourceId()));
            }
            if (filters.from() != null) {
                conditions.add(criteria.greaterThanOrEqualTo(root.<Instant>get("createdAt"), filters.from()));
            }
            if (filters.to() != null) {
                conditions.add(criteria.lessThanOrEqualTo(root.<Instant>get("createdAt"), filters.to()));
            }
            return criteria.and(conditions.toArray(Predicate[]::new));
        };
    }

    static NotFoundException notFound() {
        return new NotFoundException("The impact was not found.");
    }

    public record Filters(ReviewStatus status, MatchConfidence confidence, UUID sourceId, Instant from, Instant to) {}
}
