package io.sourceripple.unit.content;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import io.sourceripple.entity.enums.ChangeType;
import io.sourceripple.entity.enums.SourceKind;
import io.sourceripple.service.change.SectionDiffService;
import io.sourceripple.service.change.SectionDiffService.ChangedSection;
import io.sourceripple.service.content.ExtractionRuleSetPool;
import io.sourceripple.service.content.HtmlPageAdapter;
import io.sourceripple.service.content.NormalizedDocument;
import io.sourceripple.service.content.NormalizedSection;
import io.sourceripple.support.Fixtures;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

class HtmlPageAdapterTest {

    private final HtmlPageAdapter adapter = new HtmlPageAdapter();
    private final ExtractionRuleSetPool rules = new ExtractionRuleSetPool();

    @Test
    void producesTheSameStableKeysOnEveryRun() {
        NormalizedDocument first = adapt(Fixtures.read("payments-v1.html"));
        NormalizedDocument second = adapt(Fixtures.read("payments-v1.html"));

        assertThat(keys(first))
                .containsExactly("payments", "payments/parameters", "payments/responses", "payments/errors");
        assertThat(second).isEqualTo(first);
        assertThat(first.title()).isEqualTo("Vendor Payments API");
    }

    @Test
    void navHeaderFooterAndScriptEditsLeaveEveryHashUnchanged() {
        NormalizedDocument original = adapt(Fixtures.read("payments-v1.html"));
        NormalizedDocument chromeOnly = adapt(Fixtures.read("nav-footer-only-change.html"));

        assertThat(chromeOnly.sections()).isEqualTo(original.sections());
        assertThat(chromeOnly.contentSha256()).isEqualTo(original.contentSha256());
    }

    @Test
    void headingsInOtherScriptsGetKeysOfTheirOwn() {
        NormalizedDocument japanese = adapt(html("<h2>認証</h2><p>a</p><h2>料金</h2><p>b</p><h2>制限</h2><p>c</p>"));
        NormalizedDocument bengali = adapt(html("<h2>লগইন</h2><p>a</p><h2>বিল</h2><p>b</p>"));

        assertThat(keys(japanese)).containsExactly("認証", "料金", "制限");
        assertThat(keys(bengali)).containsExactly("লগইন", "বিল");
    }

    @Test
    void aSectionAddedAboveOthersInAnotherScriptIsTheOnlyChange() {
        String body = "<h2>認証</h2><p>a</p><h2>料金</h2><p>b</p><h2>制限</h2><p>c</p>";
        NormalizedDocument before = adapt(html(body));
        NormalizedDocument after = adapt(html("<h2>概要</h2><p>new</p>" + body));

        List<ChangedSection> changes = new SectionDiffService().compare(before.sections(), after.sections());

        assertThat(changes).extracting(ChangedSection::key, ChangedSection::type)
                .containsExactly(tuple("概要", ChangeType.ADDED));
    }

    private static byte[] html(String main) {
        return ("<html><body><main>" + main + "</main></body></html>").getBytes(StandardCharsets.UTF_8);
    }

    private NormalizedDocument adapt(byte[] body) {
        NormalizedDocument document =
                adapter.adapt(body, null, "https://vendor.example/payments", rules.defaultFor(SourceKind.HTML));
        assertThat(document.kind()).isEqualTo(SourceKind.HTML);
        return document;
    }

    private static List<String> keys(NormalizedDocument document) {
        return document.sections().stream().map(NormalizedSection::key).toList();
    }

}
