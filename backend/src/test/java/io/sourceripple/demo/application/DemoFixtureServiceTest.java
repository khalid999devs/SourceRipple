package io.sourceripple.demo.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.sourceripple.content.application.ExtractionRuleSetPool;
import io.sourceripple.content.domain.NormalizedSection;
import io.sourceripple.content.domain.SourceKind;
import io.sourceripple.content.infrastructure.HtmlPageAdapter;
import io.sourceripple.content.infrastructure.RssFeedAdapter;
import io.sourceripple.shared.api.error.status.BadRequestException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

class DemoFixtureServiceTest {

    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    private final DemoFixtureService service = new DemoFixtureService(jdbc);
    private final ExtractionRuleSetPool rulePool = new ExtractionRuleSetPool();
    private final HtmlPageAdapter htmlAdapter = new HtmlPageAdapter();
    private final RssFeedAdapter rssAdapter = new RssFeedAdapter();

    @Test
    @SuppressWarnings("unchecked")
    void defaultsToV1AndPersistsValidSwitch() {
        when(jdbc.query(anyString(), any(RowMapper.class), eq(DemoFixtureService.FIXTURE_VERSION_KEY)))
                .thenReturn(List.of());

        assertThat(service.currentVersion()).isEqualTo("v1");
        assertThat(service.setVersion("v2")).isEqualTo("v2");
        verify(jdbc).update(anyString(), eq(DemoFixtureService.FIXTURE_VERSION_KEY), eq("{\"version\":\"v2\"}"));
    }

    @Test
    void rejectsUnknownVersion() {
        assertThatThrownBy(() -> service.setVersion("v3")).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> service.setVersion(null)).isInstanceOf(BadRequestException.class);
    }

    @Test
    @SuppressWarnings("unchecked")
    void templatesMatchAppendixASectionsAndChanges() {
        when(jdbc.query(anyString(), any(RowMapper.class), eq(DemoFixtureService.FIXTURE_VERSION_KEY)))
                .thenReturn(List.of("v1"), List.of("v2"), List.of("v1"), List.of("v2"), List.of("v1"), List.of("v2"));

        String paymentsV1 = service.loadTemplate("payments.html");
        String paymentsV2 = service.loadTemplate("payments.html");
        var docV1 = htmlAdapter.adapt(
                paymentsV1.getBytes(StandardCharsets.UTF_8),
                StandardCharsets.UTF_8,
                "http://localhost/demo/vendor/payments",
                rulePool.defaultFor(SourceKind.HTML));
        var docV2 = htmlAdapter.adapt(
                paymentsV2.getBytes(StandardCharsets.UTF_8),
                StandardCharsets.UTF_8,
                "http://localhost/demo/vendor/payments",
                rulePool.defaultFor(SourceKind.HTML));

        assertThat(docV1.sections().stream().map(NormalizedSection::key).toList())
                .contains("payments/parameters");
        assertThat(docV1.textLength()).isGreaterThanOrEqualTo(200);
        assertThat(findSection(docV1.sections(), "payments/parameters").text()).contains("customer_id");
        assertThat(findSection(docV2.sections(), "payments/parameters").text()).contains("customer_reference");
        assertThat(paymentsV1).contains("2025");
        assertThat(paymentsV2).contains("2026");

        String nutritionV1 = service.loadTemplate("nutrition.html");
        String nutritionV2 = service.loadTemplate("nutrition.html");
        assertThat(nutritionV2).isEqualTo(nutritionV1);

        var feedV1 = rssAdapter.adapt(
                service.loadTemplate("feed.xml").getBytes(StandardCharsets.UTF_8),
                StandardCharsets.UTF_8,
                "http://localhost/demo/vendor/feed.xml",
                rulePool.defaultFor(SourceKind.RSS));
        var feedV2 = rssAdapter.adapt(
                service.loadTemplate("feed.xml").getBytes(StandardCharsets.UTF_8),
                StandardCharsets.UTF_8,
                "http://localhost/demo/vendor/feed.xml",
                rulePool.defaultFor(SourceKind.RSS));
        assertThat(feedV1.sections()).hasSize(2);
        assertThat(feedV2.sections()).hasSize(3);
    }

    private static NormalizedSection findSection(List<NormalizedSection> sections, String key) {
        return sections.stream().filter(s -> s.key().equals(key)).findFirst().orElseThrow();
    }
}
