package io.sourceripple.impact.api.dto.triage;

import io.sourceripple.impact.domain.model.ReviewStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReviewImpactRequest(@NotNull ReviewStatus status, @Size(max = 2000) String note) {}
