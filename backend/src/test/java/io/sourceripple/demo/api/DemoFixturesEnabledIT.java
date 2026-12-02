package io.sourceripple.demo.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.sourceripple.content.application.ExtractionRuleSetPool;
import io.sourceripple.content.domain.NormalizedSection;
import io.sourceripple.content.domain.SourceKind;
import io.sourceripple.content.infrastructure.HtmlPageAdapter;
import io.sourceripple.support.AbstractIntegrationTest;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest(properties = "sourceripple.demo.enabled=true")
class DemoFixturesEnabledIT extends AbstractIntegrationTest {

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private HtmlPageAdapter htmlAdapter;

    @Autowired
    private ExtractionRuleSetPool rulePool;

    @BeforeEach
    void resetFixtureVersion() {
        jdbc.update("DELETE FROM app_settings WHERE key = 'demo.fixture.version'");
    }

    @Test
    void servesFixturesAndSwitchesVersionsPersistedInDatabase() throws Exception {
        String paymentsV1 = mvc.perform(get("/demo/vendor/payments"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML))
                .andExpect(content().string(containsString("customer_id")))
                .andExpect(content().string(containsString("2025")))
                .andReturn()
                .getResponse()
                .getContentAsString();

        var parsedV1 = htmlAdapter.adapt(
                paymentsV1.getBytes(StandardCharsets.UTF_8),
                StandardCharsets.UTF_8,
                "http://localhost/demo/vendor/payments",
                rulePool.defaultFor(SourceKind.HTML));
        assertThat(parsedV1.sections().stream().map(NormalizedSection::key).toList())
                .contains("payments/parameters");

        String nutritionV1 = mvc.perform(get("/demo/vendor/nutrition"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String feedV1 = mvc.perform(get("/demo/vendor/feed.xml"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.parseMediaType("application/rss+xml")))
                .andReturn()
                .getResponse()
                .getContentAsString();
        assertThat(feedV1.split("<item>", -1).length - 1).isEqualTo(2);

        var maintainer = registerAndLogin("MAINTAINER");
        mvc.perform(put("/api/v1/admin/demo/fixture")
                        .cookie(maintainer)
                        .with(xsrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"version\": \"v2\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("FORBIDDEN"));

        var admin = createAdminAndLogin();
        mvc.perform(put("/api/v1/admin/demo/fixture")
                        .cookie(admin)
                        .with(xsrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"version\": \"v3\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_FAILED"));

        mvc.perform(put("/api/v1/admin/demo/fixture")
                        .cookie(admin)
                        .with(xsrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"version\": \"v2\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value("v2"));

        assertThat(jdbc.queryForObject(
                        "SELECT value ->> 'version' FROM app_settings WHERE key = 'demo.fixture.version'",
                        String.class))
                .isEqualTo("v2");

        mvc.perform(get("/api/v1/admin/demo/fixture").cookie(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value("v2"));

        mvc.perform(get("/demo/vendor/payments"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("customer_reference")))
                .andExpect(content().string(containsString("2026")));

        String nutritionV2 = mvc.perform(get("/demo/vendor/nutrition"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        assertThat(nutritionV2).isEqualTo(nutritionV1);

        String feedV2 = mvc.perform(get("/demo/vendor/feed.xml"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        assertThat(feedV2.split("<item>", -1).length - 1).isEqualTo(3);
    }
}
