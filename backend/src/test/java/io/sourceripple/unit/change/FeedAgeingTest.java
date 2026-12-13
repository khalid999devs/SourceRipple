package io.sourceripple.unit.change;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import io.sourceripple.entity.enums.ChangeType;
import io.sourceripple.entity.enums.SourceKind;
import io.sourceripple.service.change.SectionDiffService;
import io.sourceripple.service.change.SectionDiffService.ChangedSection;
import io.sourceripple.service.content.NormalizedSection;
import io.sourceripple.service.impact.ImpactService;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class FeedAgeingTest {

    private final SectionDiffService diffs = new SectionDiffService();

    @Test
    void anEntryPushedOffTheEndOfANewestFirstFeedIsNotARemoval() {
        List<ChangedSection> changes = feed(entries("g5", "g4", "g3", "g2", "g1"), entries("g6", "g5", "g4", "g3", "g2"));

        assertThat(changes).extracting(ChangedSection::key, ChangedSection::type)
                .containsExactly(tuple("g6", ChangeType.ADDED));
    }

    @Test
    void aDependencyOnTheAgedOutEntryRaisesNoImpact() {
        List<ChangedSection> changes = feed(entries("g5", "g4", "g3", "g2", "g1"), entries("g6", "g5", "g4", "g3", "g2"));
        Map<String, ChangedSection> bySection =
                changes.stream().collect(Collectors.toMap(ChangedSection::key, Function.identity()));

        assertThat(ImpactService.classify("g1", bySection)).isNull();
    }

    @Test
    void anEntryPushedOffTheTopOfAnOldestFirstFeedIsNotARemoval() {
        List<ChangedSection> changes = feed(entries("g1", "g2", "g3", "g4", "g5"), entries("g2", "g3", "g4", "g5", "g6"));

        assertThat(changes).extracting(ChangedSection::key, ChangedSection::type)
                .containsExactly(tuple("g6", ChangeType.ADDED));
    }

    @Test
    void severalNewEntriesPushOutAsManyOldOnes() {
        List<ChangedSection> changes = feed(entries("g5", "g4", "g3", "g2", "g1"), entries("g8", "g7", "g6", "g5", "g4"));

        assertThat(changes).extracting(ChangedSection::type).containsOnly(ChangeType.ADDED).hasSize(3);
    }

    @Test
    void anEntryWithdrawnFromTheMiddleIsStillReported() {
        List<ChangedSection> changes = feed(entries("g5", "g4", "g3", "g2", "g1"), entries("g6", "g5", "g3", "g2", "g1"));

        assertThat(changes).extracting(ChangedSection::key, ChangedSection::type)
                .containsExactlyInAnyOrder(tuple("g6", ChangeType.ADDED), tuple("g4", ChangeType.REMOVED));
    }

    @Test
    void anEntryThatLeavesWhenNothingNewArrivedIsStillReported() {
        List<ChangedSection> changes = feed(entries("g5", "g4", "g3", "g2", "g1"), entries("g5", "g4", "g3", "g2"));

        assertThat(changes).extracting(ChangedSection::key, ChangedSection::type)
                .containsExactly(tuple("g1", ChangeType.REMOVED));
    }

    @Test
    void aSectionMissingFromAPageIsStillARemoval() {
        List<ChangedSection> changes = diffs.compare(
                SourceKind.HTML, entries("g5", "g4", "g3", "g2", "g1"), entries("g6", "g5", "g4", "g3", "g2"));

        assertThat(changes).extracting(ChangedSection::key, ChangedSection::type)
                .containsExactlyInAnyOrder(tuple("g6", ChangeType.ADDED), tuple("g1", ChangeType.REMOVED));
    }

    private List<ChangedSection> feed(List<NormalizedSection> before, List<NormalizedSection> after) {
        return diffs.compare(SourceKind.RSS, before, after);
    }

    // Every entry has its own title and text, so no two entries look alike to the fuzzy matcher.
    private static List<NormalizedSection> entries(String... keys) {
        return Arrays.stream(keys)
                .map(key -> NormalizedSection.of(key, "Release " + key, "Notes for " + key + " " + key.repeat(3)))
                .toList();
    }
}
