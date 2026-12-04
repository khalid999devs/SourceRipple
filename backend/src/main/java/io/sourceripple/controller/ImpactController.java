package io.sourceripple.controller;

import io.sourceripple.dto.PageResponse;
import io.sourceripple.dto.impact.ImpactResponse;
import io.sourceripple.dto.impact.ReviewImpactRequest;
import io.sourceripple.entity.enums.MatchConfidence;
import io.sourceripple.entity.enums.ReviewStatus;
import io.sourceripple.security.AuthenticatedUser;
import io.sourceripple.service.impact.ImpactQueryService;
import io.sourceripple.service.impact.ImpactQueryService.Filters;
import io.sourceripple.service.impact.ImpactReviewService;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
class ImpactController {

    private final ImpactQueryService queries;
    private final ImpactReviewService reviews;

    ImpactController(ImpactQueryService queries, ImpactReviewService reviews) {
        this.queries = queries;
        this.reviews = reviews;
    }

    @GetMapping("/projects/{projectId}/impacts")
    PageResponse<ImpactResponse> list(@PathVariable UUID projectId,
            @RequestParam(required = false) ReviewStatus status,
            @RequestParam(required = false) MatchConfidence confidence,
            @RequestParam(required = false) UUID sourceId,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return queries.list(projectId, new Filters(status, confidence, sourceId, from, to), page, size);
    }

    @GetMapping("/impacts/{id}")
    ImpactResponse get(@PathVariable UUID id) {
        return queries.get(id);
    }

    @PatchMapping("/impacts/{id}")
    ImpactResponse review(@PathVariable UUID id, @Valid @RequestBody ReviewImpactRequest request,
            @AuthenticationPrincipal AuthenticatedUser reviewer) {
        return reviews.review(id, request, reviewer.getId());
    }
}
