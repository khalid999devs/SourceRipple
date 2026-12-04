package io.sourceripple.content.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import io.sourceripple.content.application.ExtractionRuleSetPool;
import io.sourceripple.content.domain.NormalizedDocument;
import io.sourceripple.content.domain.NormalizedSection;
import io.sourceripple.content.domain.SourceKind;
import io.sourceripple.support.Fixtures;
import org.junit.jupiter.api.Test;

class RssFeedAdapterTest {

    private final RssFeedAdapter adapter = new RssFeedAdapter();
    private final ExtractionRuleSetPool rules = new ExtractionRuleSetPool();

    @Test
    void mapsItemsToSectionsKeyedByGuidThenLink() {
        NormalizedDocument feed = adapt(Fixtures.read("feed-v1.xml"));

        assertThat(feed.title()).isEqualTo("Vendor API Changelog");
        assertThat(feed.sections())
                .extracting(NormalizedSection::key)
                .containsExactly("changelog-2026-10-01", "https://vendor.example/changelog/nutrition");
        assertThat(feed.sections().getFirst().text()).isEqualTo("The Payments endpoint is generally available.");
    }

    private NormalizedDocument adapt(byte[] body) {
        NormalizedDocument document =
                adapter.adapt(body, null, "https://vendor.example/", rules.defaultFor(SourceKind.RSS));
        assertThat(document.kind()).isEqualTo(SourceKind.RSS);
        return document;
    }
}
