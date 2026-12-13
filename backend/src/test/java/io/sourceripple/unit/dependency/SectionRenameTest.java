package io.sourceripple.unit.dependency;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import io.sourceripple.entity.Dependency;
import io.sourceripple.entity.Watch;
import io.sourceripple.entity.enums.ChangeType;
import io.sourceripple.entity.enums.MatchConfidence;
import io.sourceripple.entity.enums.MatchState;
import io.sourceripple.entity.enums.ObjectType;
import io.sourceripple.entity.enums.SourceKind;
import io.sourceripple.entity.enums.WatchMode;
import io.sourceripple.entity.enums.WatchStatus;
import io.sourceripple.repository.DependencyRepository;
import io.sourceripple.repository.WatchRepository;
import io.sourceripple.service.change.SectionDiffService;
import io.sourceripple.service.change.SectionDiffService.ChangedSection;
import io.sourceripple.service.content.ExtractionRuleSetPool;
import io.sourceripple.service.content.HtmlPageAdapter;
import io.sourceripple.service.content.NormalizedSection;
import io.sourceripple.service.dependency.SectionRenameService;
import io.sourceripple.service.impact.ImpactService;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

// The three steps from issue 163: pin a section, rename its anchor, then edit the renamed section.
class SectionRenameTest {

    private static final UUID SOURCE = UUID.randomUUID();
    private static final String PINNED = "<h2 id=\"params\">Parameters</h2><p>amount, currency and customer</p>";
    private static final String RENAMED =
            "<h2 id=\"request-parameters\">Parameters</h2><p>amount, currency and customer</p>";
    private static final String EDITED =
            "<h2 id=\"request-parameters\">Parameters</h2><p>amount, currency and customer_id</p>";

    private final SectionDiffService diffs = new SectionDiffService();
    private final DependencyRepository dependencies = mock(DependencyRepository.class);
    private final WatchRepository watches = mock(WatchRepository.class);
    private final SectionRenameService renames = new SectionRenameService(dependencies, watches);

    private Dependency dependency;
    private Watch sectionWatch;

    @BeforeEach
    void pinTheParametersSection() {
        Watch owner = mock(Watch.class);
        when(owner.getId()).thenReturn(UUID.randomUUID());
        dependency = new Dependency(owner, "params", ObjectType.SERVICE, "billing-api", "Billing API", null, null,
                true, Instant.EPOCH);
        sectionWatch = new Watch(null, null, "Payments", WatchMode.SECTIONS, List.of("intro", "params"), 24, true,
                WatchStatus.ACTIVE, null, Instant.EPOCH);

        when(dependencies.findBySourceIdAndSectionKeyIn(eq(SOURCE), anyCollection())).thenReturn(List.of(dependency));
        when(watches.findBySourceIdAndMode(SOURCE, WatchMode.SECTIONS)).thenReturn(List.of(sectionWatch));
    }

    @Test
    void aDependencyOnARenamedSectionKeepsRaisingImpacts() {
        List<ChangedSection> rename = diffs.compare(sections(PINNED), sections(RENAMED));

        assertThat(rename).singleElement().satisfies(change -> {
            assertThat(change.key()).isEqualTo("request-parameters");
            assertThat(change.previousKey()).isEqualTo("params");
            assertThat(change.state()).isEqualTo(MatchState.UNCERTAIN);
        });
        assertThat(classify(rename)).isEqualTo(MatchConfidence.UNCERTAIN);

        renames.follow(SOURCE, rename);
        assertThat(dependency.getSectionKey()).isEqualTo("request-parameters");
        assertThat(sectionWatch.getSectionKeys()).containsExactly("intro", "request-parameters");

        List<ChangedSection> edit = diffs.compare(sections(RENAMED), sections(EDITED));
        assertThat(edit).singleElement().extracting(ChangedSection::previousKey).isNull();
        assertThat(classify(edit)).isEqualTo(MatchConfidence.MATCHED);
    }

    @Test
    void aRemovedSectionIsReportedAsBeforeAndNothingMoves() {
        List<ChangedSection> removal = diffs.compare(sections(PINNED), sections("<h2 id=\"errors\">Errors</h2>"));

        assertThat(removal).filteredOn(change -> change.type() == ChangeType.REMOVED).singleElement()
                .satisfies(change -> {
                    assertThat(change.key()).isEqualTo("params");
                    assertThat(change.previousKey()).isNull();
                });
        assertThat(classify(removal)).isEqualTo(MatchConfidence.UNCERTAIN);

        renames.follow(SOURCE, removal);
        verifyNoInteractions(dependencies, watches);
        assertThat(dependency.getSectionKey()).isEqualTo("params");
    }

    @Test
    void aDependencyStaysWhenTheSameObjectAlreadyDependsOnTheNewKey() {
        when(dependencies.duplicate(any(), eq("request-parameters"), eq("billing-api"), any())).thenReturn(true);

        renames.follow(SOURCE, diffs.compare(sections(PINNED), sections(RENAMED)));

        assertThat(dependency.getSectionKey()).isEqualTo("params");
    }

    @Test
    void aSectionWatchDoesNotListTheSameKeyTwice() {
        Watch both = new Watch(null, null, "Payments", WatchMode.SECTIONS, List.of("params", "request-parameters"),
                24, true, WatchStatus.ACTIVE, null, Instant.EPOCH);

        both.followSections(Map.of("params", "request-parameters"));

        assertThat(both.getSectionKeys()).containsExactly("request-parameters");
    }

    private MatchConfidence classify(List<ChangedSection> changes) {
        return ImpactService.classify(dependency.getSectionKey(), ImpactService.bySection(changes));
    }

    private static List<NormalizedSection> sections(String main) {
        byte[] html = ("<html><body><main>" + main + "</main></body></html>").getBytes(StandardCharsets.UTF_8);
        return new HtmlPageAdapter()
                .adapt(html, null, "https://vendor.example/payments",
                        new ExtractionRuleSetPool().defaultFor(SourceKind.HTML))
                .sections();
    }
}
