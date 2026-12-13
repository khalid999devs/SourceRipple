package io.sourceripple.unit.content;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.sourceripple.entity.enums.SourceKind;
import io.sourceripple.exception.UnsupportedContentException;
import io.sourceripple.service.content.ExtractionRuleSetPool;
import io.sourceripple.service.content.HtmlPageAdapter;
import io.sourceripple.service.content.OpenApiAdapter;
import io.sourceripple.service.content.RssFeedAdapter;
import io.sourceripple.service.content.SourceAdapterFactory;
import java.util.List;
import org.junit.jupiter.api.Test;

class SourceAdapterFactoryTest {

    private final SourceAdapterFactory factory = new SourceAdapterFactory(
            List.of(new HtmlPageAdapter(), new RssFeedAdapter(), new OpenApiAdapter()), new ExtractionRuleSetPool());

    @Test
    void picksTheAdapterFromTheContentType() {
        assertThat(factory.select("text/html", new byte[0]).kind()).isEqualTo(SourceKind.HTML);
        assertThat(factory.select("application/xhtml+xml", new byte[0]).kind()).isEqualTo(SourceKind.HTML);
        assertThat(factory.select("application/rss+xml", new byte[0]).kind()).isEqualTo(SourceKind.RSS);
        assertThat(factory.select("application/atom+xml", new byte[0]).kind()).isEqualTo(SourceKind.RSS);
    }

    @Test
    void jsonAndYamlGoToTheOpenApiAdapter() {
        assertThat(factory.select("application/json", new byte[0]).kind()).isEqualTo(SourceKind.OPENAPI);
        assertThat(factory.select("application/yaml", new byte[0]).kind()).isEqualTo(SourceKind.OPENAPI);
        assertThat(factory.select("application/vnd.oai.openapi+json", new byte[0]).kind())
                .isEqualTo(SourceKind.OPENAPI);
    }

    @Test
    void anOpenApiFileServedAsPlainTextIsRecognised() {
        assertThat(factory.select("text/plain", "openapi: 3.1.0\ninfo:\n  title: Payments\n".getBytes()).kind())
                .isEqualTo(SourceKind.OPENAPI);
        assertThat(factory.select("text/plain", "\uFEFF{\"info\":{},\"openapi\":\"3.0.0\"}".getBytes()).kind())
                .isEqualTo(SourceKind.OPENAPI);
        assertThat(factory.select("text/plain", "<!doctype html><p>openapi: 3.0</p>".getBytes()).kind())
                .isEqualTo(SourceKind.HTML);
        assertThatThrownBy(() -> factory.select("text/plain", "Just some notes.".getBytes()))
                .isInstanceOf(UnsupportedContentException.class);
    }

    @Test
    void rejectsContentThatIsNeitherHtmlNorAFeed() {
        assertThatThrownBy(() -> factory.select("application/xml", "<invoice><total>3</total></invoice>".getBytes()))
                .isInstanceOf(UnsupportedContentException.class);
    }

}
