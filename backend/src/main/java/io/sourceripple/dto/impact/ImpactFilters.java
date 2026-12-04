package io.sourceripple.dto.impact;

import io.sourceripple.entity.enums.MatchConfidence;
import io.sourceripple.entity.enums.ReviewStatus;
import java.time.Instant;
import java.util.UUID;

public record ImpactFilters(
        ReviewStatus status, MatchConfidence confidence, UUID sourceId, Instant from, Instant to) {}
