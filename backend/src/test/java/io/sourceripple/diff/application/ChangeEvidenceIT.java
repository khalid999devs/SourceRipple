package io.sourceripple.diff.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import io.sourceripple.monitor.application.MonitorService;
import io.sourceripple.monitor.application.pacing.HostPacer;
import io.sourceripple.monitor.domain.model.RunTrigger;
import io.sourceripple.support.AbstractIntegrationTest;
import io.sourceripple.support.Fixtures;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import mockwebserver3.Dispatcher;
import mockwebserver3.MockResponse;
import mockwebserver3.MockWebServer;
import mockwebserver3.RecordedRequest;
import okio.Buffer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest(properties = "sourceripple.watches.versions-retained=2")
class ChangeEvidenceIT extends AbstractIntegrationTest {

    @Autowired
    private MonitorService monitor;

    @Autowired
    private JdbcTemplate jdbc;

    @MockitoBean
    private HostPacer hostPacer;

    @Test
    void evidenceSurvivesPruningAndRepeatedTransitionsDoNotRepeatEvents() throws Exception {
        when(hostPacer.reserve(anyString())).thenReturn(Optional.empty());
        var owner = registerAndLogin("MAINTAINER");
        String project = createProject(owner, createOrganization(owner, "Changes"), "Checkout");
        AtomicReference<String> fixture = new AtomicReference<>("payments-v1.html");

        try (MockWebServer vendor = new MockWebServer()) {
            vendor.setDispatcher(new Dispatcher() {
                @Override
                public MockResponse dispatch(RecordedRequest request) {
                    if (request.getUrl().encodedPath().equals("/robots.txt")) {
                        return new MockResponse.Builder().addHeader("Content-Type", "text/plain")
                                .body("User-agent: *\nDisallow: /private\n").build();
                    }
                    return new MockResponse.Builder().addHeader("Content-Type", "text/html")
                            .body(new Buffer().write(Fixtures.read(fixture.get()))).build();
                }
            });
            vendor.start(18089);
            var created = postJson("/api/v1/projects/" + project + "/watches", owner,
                    "{\"url\":\"%s\",\"mode\":\"WHOLE_PAGE\"}".formatted(vendor.url("/docs")))
                    .andExpect(status().isCreated()).andExpect(jsonPath("$.baselineStatus").value("READY"));
            String sourceId = JsonPath.read(created.andReturn().getResponse().getContentAsString(), "$.sourceId");
            UUID source = UUID.fromString(sourceId);

            fixture.set("payments-v2.html");
            check(source);
            UUID firstEvent = jdbc.queryForObject("select id from change_events where source_id = ?", UUID.class, source);
            assertThat(count("select count(*) from source_versions where source_id = ?", source)).isEqualTo(2);
            check(source);
            assertThat(count("select count(*) from change_events where source_id = ?", source)).isEqualTo(1);

            fixture.set("payments-v1.html");
            check(source);
            fixture.set("payments-v2.html");
            check(source);
            assertThat(count("select count(*) from change_events where source_id = ?", source)).isEqualTo(2);
            assertThat(count("select count(*) from source_versions where source_id = ?", source)).isEqualTo(2);
            assertThat(jdbc.queryForObject(
                    "select from_version_id is null and to_version_id is null from change_events where id = ?",
                    Boolean.class, firstEvent)).isTrue();
            assertThat(jdbc.queryForObject("select new_text from change_event_sections where change_event_id = ?",
                    String.class, firstEvent)).contains("customer_reference");
        }
    }

    private long count(String sql, UUID source) {
        return jdbc.queryForObject(sql, Long.class, source);
    }

    private void check(UUID source) {
        jdbc.update("update sources set next_check_at = now() - interval '1 second' where id = ?", source);
        assertThat(monitor.runDueWork(Duration.ofSeconds(10), RunTrigger.TICK).sourcesProcessed()).isEqualTo(1);
    }
}
