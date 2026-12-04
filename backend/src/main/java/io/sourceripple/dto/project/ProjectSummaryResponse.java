package io.sourceripple.dto.project;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record ProjectSummaryResponse(
        UUID projectId,
        long watchCount,
        long failingSources,
        Instant lastCheckAt,
        Map<String, Long> impactsByStatus) {}
