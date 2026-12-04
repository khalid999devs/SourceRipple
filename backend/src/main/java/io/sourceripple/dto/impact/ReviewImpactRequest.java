package io.sourceripple.dto.impact;

import io.sourceripple.entity.enums.ReviewStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReviewImpactRequest(@NotNull ReviewStatus status, @Size(max = 2000) String note) {}
