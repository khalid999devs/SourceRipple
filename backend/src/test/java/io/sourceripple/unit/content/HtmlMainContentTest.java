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
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

// Which part of a page is read as its content.
class HtmlMainContentTest {

    private final HtmlPageAdapter adapter = new HtmlPageAdapter();
    private final ExtractionRuleSetPool rules = new ExtractionRuleSetPool();

    @Test
    void everyArticleIsReadWhenThePageHasNoMain() {
        NormalizedDocument before = adapt("""
                <article><h2>v2.1</h2><p>Faster</p></article>
                <article><h2>v2.0</h2><p>Field customer_id required</p></article>""");
        NormalizedDocument after = adapt("""
                <article><h2>v2.1</h2><p>Faster</p></article>
                <article><h2>v2.0</h2><p>Field customer_ref required</p></article>""");

        assertThat(keys(before)).containsExactly("v2-1", "v2-0");

        List<ChangedSection> changes = new SectionDiffService().compare(before.sections(), after.sections());
        assertThat(changes).extracting(ChangedSection::key, ChangedSection::type)
                .containsExactly(tuple("v2-0", ChangeType.MODIFIED));
    }

    @Test
    void textOutsideTheArticlesIsStillLeftOut() {
        NormalizedDocument document = adapt("""
                <article><h2>v2.1</h2><p>Faster</p></article>
                <div class="promo"><p>Try our new plan</p></div>
                <article><h2>v2.0</h2><p>Slower</p></article>""");

        assertThat(document.sections()).extracting(NormalizedSection::text).containsExactly("Faster", "Slower");
    }

    @Test
    void aSingleMainIsReadAsBeforeEvenWithArticlesInside() {
        NormalizedDocument document = adapt("""
                <div><h2>Outside</h2><p>skip</p></div>
                <main><p>Intro</p>
                  <article><h2>One</h2><p>a</p></article>
                  <article><h2>Two</h2><p>b</p></article>
                </main>""");

        assertThat(keys(document)).containsExactly("_intro", "one", "two");
    }

    @Test
    void anArticleInsideAnotherIsReadOnceAsPartOfIt() {
        NormalizedDocument document = adapt("""
                <article><h2>Post</h2><p>Body</p>
                  <article><h3>Comment</h3><p>Nice</p></article>
                </article>""");

        assertThat(keys(document)).containsExactly("post", "post/comment");
        assertThat(document.sections()).extracting(NormalizedSection::text).containsExactly("Body", "Nice");
    }

    private NormalizedDocument adapt(String body) {
        byte[] html = ("<html><head><title>Changelog</title></head><body>" + body + "</body></html>")
                .getBytes(StandardCharsets.UTF_8);
        return adapter.adapt(html, null, "https://vendor.example/changelog", rules.defaultFor(SourceKind.HTML));
    }

    private static List<String> keys(NormalizedDocument document) {
        return document.sections().stream().map(NormalizedSection::key).toList();
    }
}
