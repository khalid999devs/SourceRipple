package io.sourceripple.dto.change;

import io.sourceripple.dto.impact.ImpactResponse;
import java.util.List;

public record ChangeResponse(
        ChangeSummaryResponse change,
        List<ChangeSectionResponse> sections,
        List<ImpactResponse> affectedDependencies) {}
