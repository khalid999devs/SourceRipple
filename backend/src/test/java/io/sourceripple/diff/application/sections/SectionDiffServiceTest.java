package io.sourceripple.diff.application.sections;

import static org.assertj.core.api.Assertions.assertThat;

import io.sourceripple.content.application.ExtractionRuleSetPool;
import io.sourceripple.content.domain.NormalizedSection;
import io.sourceripple.content.domain.SourceKind;
import io.sourceripple.content.infrastructure.HtmlPageAdapter;
import io.sourceripple.diff.domain.model.ChangeEventSection.DiffOp;
import io.sourceripple.diff.domain.model.ChangeEventSection.Operation;
import io.sourceripple.diff.domain.model.ChangeType;
import io.sourceripple.diff.domain.model.MatchState;
import io.sourceripple.support.Fixtures;
import java.util.List;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class SectionDiffServiceTest {

    private final SectionDiffService diffs = new SectionDiffService();

    @Test
    void vendorFixtureChangesOnlyItsParametersAndPreservesEvidence() {
        var changes = diffs.compare(sections("payments-v1.html"), sections("payments-v2.html"));
        assertThat(changes).singleElement().satisfies(change -> {
            assertThat(change.key()).isEqualTo("payments/parameters");
            assertThat(change.type()).isEqualTo(ChangeType.MODIFIED);
            assertThat(change.state()).isEqualTo(MatchState.MATCHED);
            assertThat(change.oldText()).contains("customer_id");
            assertThat(change.newText()).contains("customer_reference");
            assertThat(rebuild(change.ops(), Operation.INSERT)).isEqualTo(change.oldText());
            assertThat(rebuild(change.ops(), Operation.DELETE)).isEqualTo(change.newText());
        });
    }

    @Test
    void aRenamedHeadingWithSimilarContentIsUncertain() {
        NormalizedSection before = NormalizedSection.of("parameters", "Payment parameters",
                "Include a reference to identify each customer payment safely.");
        NormalizedSection after = NormalizedSection.of("request-parameters", "Payments parameters",
                "Include a reference to identify each customer payment securely.");

        assertThat(diffs.compare(List.of(before), List.of(after))).singleElement().satisfies(change -> {
            assertThat(change.key()).isEqualTo("parameters");
            assertThat(change.type()).isEqualTo(ChangeType.MODIFIED);
            assertThat(change.state()).isEqualTo(MatchState.UNCERTAIN);
        });
    }

    @Test
    void similarHeadingsWithUnrelatedContentRemainAnAdditionAndARemoval() {
        NormalizedSection before = NormalizedSection.of("old", "Request parameters", "Enter the customer's identifier.");
        NormalizedSection after = NormalizedSection.of("new", "Request parameters", "Warehouse inventory is disabled.");
        assertThat(diffs.compare(List.of(before), List.of(after)))
                .extracting(SectionDiffService.ChangedSection::type)
                .containsExactly(ChangeType.REMOVED, ChangeType.ADDED);
    }

    private static List<NormalizedSection> sections(String name) {
        return new HtmlPageAdapter().adapt(Fixtures.read(name), null, "https://vendor.example/docs",
                new ExtractionRuleSetPool().defaultFor(SourceKind.HTML)).sections();
    }

    private static String rebuild(List<DiffOp> ops, Operation excluded) {
        return ops.stream().filter(op -> op.op() != excluded).map(DiffOp::text).collect(Collectors.joining());
    }
}
