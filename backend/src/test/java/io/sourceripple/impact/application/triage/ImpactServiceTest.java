package io.sourceripple.impact.application.triage;

import static org.assertj.core.api.Assertions.assertThat;

import io.sourceripple.diff.application.sections.SectionDiffService.ChangedSection;
import io.sourceripple.diff.domain.model.ChangeType;
import io.sourceripple.diff.domain.model.MatchState;
import io.sourceripple.impact.domain.model.MatchConfidence;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ImpactServiceTest {

    @Test
    void wholePageUsesAnyChangeAndSectionDependenciesUseTheirOwnEvidence() {
        var changes = Map.of("payments", section(ChangeType.MODIFIED, MatchState.MATCHED));
        assertThat(ImpactService.classify(null, changes)).isEqualTo(MatchConfidence.MATCHED);
        assertThat(ImpactService.classify("payments", changes)).isEqualTo(MatchConfidence.MATCHED);
        assertThat(ImpactService.classify("other", changes)).isNull();
        assertThat(ImpactService.classify(null, Map.of())).isNull();
    }

    @Test
    void marksFuzzyAndMissingSectionsUncertain() {
        assertThat(ImpactService.classify("payments", Map.of("payments",
                section(ChangeType.MODIFIED, MatchState.UNCERTAIN)))).isEqualTo(MatchConfidence.UNCERTAIN);
        assertThat(ImpactService.classify("payments", Map.of("payments",
                section(ChangeType.REMOVED, MatchState.MISSING)))).isEqualTo(MatchConfidence.UNCERTAIN);
        assertThat(ImpactService.classify("payments", Map.of("payments",
                section(ChangeType.REMOVED, MatchState.MATCHED)))).isEqualTo(MatchConfidence.MATCHED);
    }

    private static ChangedSection section(ChangeType type, MatchState state) {
        return new ChangedSection("payments", "Payments", type, state, "old", "new", List.of());
    }
}
