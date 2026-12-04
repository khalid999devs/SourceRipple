package io.sourceripple.unit.content;

import static org.assertj.core.api.Assertions.assertThat;

import io.sourceripple.entity.enums.SourceKind;
import io.sourceripple.service.content.ExtractionRuleSetPool;
import io.sourceripple.service.content.HtmlPageAdapter;
import io.sourceripple.service.content.NormalizedDocument;
import io.sourceripple.service.content.NormalizedSection;
import io.sourceripple.support.Fixtures;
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
