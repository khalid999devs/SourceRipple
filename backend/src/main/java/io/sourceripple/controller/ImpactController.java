package io.sourceripple.controller;

import io.sourceripple.dto.PageResponse;
import io.sourceripple.dto.impact.ImpactFilters;
import io.sourceripple.dto.impact.ImpactResponse;
import io.sourceripple.dto.impact.ReviewImpactRequest;
import io.sourceripple.entity.enums.MatchConfidence;
import io.sourceripple.entity.enums.ReviewStatus;
import io.sourceripple.security.AuthenticatedUser;
import io.sourceripple.service.impact.ImpactService;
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
public class ImpactController {

    private final ImpactService impacts;

    public ImpactController(ImpactService impacts) {
        this.impacts = impacts;
    }

    @GetMapping("/projects/{projectId}/impacts")
    public PageResponse<ImpactResponse> list(@PathVariable UUID projectId,
            @RequestParam(required = false) ReviewStatus status,
            @RequestParam(required = false) MatchConfidence confidence,
            @RequestParam(required = false) UUID sourceId,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        ImpactFilters filters = new ImpactFilters(status, confidence, sourceId, from, to);
        return impacts.list(projectId, filters, page, size);
    }

    @GetMapping("/impacts/{id}")
    public ImpactResponse get(@PathVariable UUID id) {
        return impacts.get(id);
    }

    @PatchMapping("/impacts/{id}")
    public ImpactResponse review(@PathVariable UUID id, @Valid @RequestBody ReviewImpactRequest request,
            @AuthenticationPrincipal AuthenticatedUser reviewer) {
        return impacts.review(id, request, reviewer.getId());
    }
}
