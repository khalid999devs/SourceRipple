package io.sourceripple.unit.content;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.sourceripple.entity.enums.SourceKind;
import io.sourceripple.exception.UnsupportedContentException;
import io.sourceripple.service.content.ExtractionRuleSetPool;
import io.sourceripple.service.content.HtmlPageAdapter;
import io.sourceripple.service.content.RssFeedAdapter;
import io.sourceripple.service.content.SourceAdapterFactory;
import java.util.List;
import org.junit.jupiter.api.Test;

class SourceAdapterFactoryTest {

    private final SourceAdapterFactory factory = new SourceAdapterFactory(
            List.of(new HtmlPageAdapter(), new RssFeedAdapter()), new ExtractionRuleSetPool());

    @Test
    void picksTheAdapterFromTheContentType() {
        assertThat(factory.select("text/html", new byte[0]).kind()).isEqualTo(SourceKind.HTML);
        assertThat(factory.select("application/xhtml+xml", new byte[0]).kind()).isEqualTo(SourceKind.HTML);
        assertThat(factory.select("application/rss+xml", new byte[0]).kind()).isEqualTo(SourceKind.RSS);
        assertThat(factory.select("application/atom+xml", new byte[0]).kind()).isEqualTo(SourceKind.RSS);
    }

    @Test
    void rejectsContentThatIsNeitherHtmlNorAFeed() {
        assertThatThrownBy(() -> factory.select("application/xml", "<invoice><total>3</total></invoice>".getBytes()))
                .isInstanceOf(UnsupportedContentException.class);
    }

}
