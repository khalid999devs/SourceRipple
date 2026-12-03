package io.sourceripple.diff.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import io.sourceripple.impact.application.triage.ImpactService;
import io.sourceripple.monitor.application.MonitorService;
import io.sourceripple.monitor.application.pacing.HostPacer;
import io.sourceripple.monitor.domain.model.RunTrigger;
import io.sourceripple.support.AbstractIntegrationTest;
import io.sourceripple.support.Fixtures;
import jakarta.servlet.http.Cookie;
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
import org.springframework.test.util.AopTestUtils;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

@SpringBootTest(properties = "sourceripple.watches.versions-retained=2")
class ChangeEvidenceIT extends AbstractIntegrationTest {

    @Autowired
    private MonitorService monitor;

    @Autowired
    private JdbcTemplate jdbc;

    @MockitoBean
    private HostPacer hostPacer;

    @MockitoSpyBean
    private ImpactService impactService;

    @Test
    void evidenceSurvivesPruningAndRepeatedTransitionsDoNotRepeatEvents() throws Exception {
        when(hostPacer.reserve(anyString())).thenReturn(Optional.empty());
        var owner = registerAndLogin("MAINTAINER");
        String organization = createOrganization(owner, "Changes");
        String project = createProject(owner, organization, "Checkout");
        String otherProject = createProject(owner, organization, "Mobile Checkout");
        AtomicReference<String> fixture = new AtomicReference<>("payments-v1.html");

        try (MockWebServer vendor = vendor(fixture)) {
            vendor.start(18089);
            var created = postJson("/api/v1/projects/" + project + "/watches", owner,
                    "{\"url\":\"%s\",\"mode\":\"WHOLE_PAGE\"}".formatted(vendor.url("/docs")))
                    .andExpect(status().isCreated()).andExpect(jsonPath("$.baselineStatus").value("READY"));
            String sourceId = JsonPath.read(created.andReturn().getResponse().getContentAsString(), "$.sourceId");
            UUID source = UUID.fromString(sourceId);
            String firstWatch = JsonPath.read(created.andReturn().getResponse().getContentAsString(), "$.watchId");
            var other = postJson("/api/v1/projects/" + otherProject + "/watches", owner,
                    "{\"url\":\"%s\",\"mode\":\"WHOLE_PAGE\"}".formatted(vendor.url("/docs")))
                    .andExpect(status().isCreated()).andExpect(jsonPath("$.sourceId").value(sourceId));
            String otherWatch = JsonPath.read(other.andReturn().getResponse().getContentAsString(), "$.watchId");
            dependency(owner, project, firstWatch, "parameters-service", "\"payments/parameters\"");
            dependency(owner, project, firstWatch, "responses-service", "\"payments/responses\"");
            dependency(owner, otherProject, otherWatch, "whole-page-service", "null");

            fixture.set("payments-v2.html");
            check(source);
            UUID firstEvent = jdbc.queryForObject("select id from change_events where source_id = ?", UUID.class, source);
            assertThat(count("select count(*) from impacts where change_event_id = ?", firstEvent)).isEqualTo(2);
            mvc.perform(get("/api/v1/projects/{id}/changes", project).cookie(owner))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.items[0].changeId").value(firstEvent.toString()));
            mvc.perform(get("/api/v1/changes/{id}", firstEvent).cookie(owner))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.affectedDependencies.length()").value(2))
                    .andExpect(jsonPath("$.sections[0].key").value("payments/parameters"));
            mvc.perform(get("/api/v1/projects/{id}/impacts", project).param("status", "NEW").cookie(owner))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.totalItems").value(1))
                    .andExpect(jsonPath("$.items[0].confidence").value("MATCHED"));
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

    @Test
    void failedImpactWriteRollsBackTheNewVersionAndChangeButRecordsTheFailedRun() throws Exception {
        when(hostPacer.reserve(anyString())).thenReturn(Optional.empty());
        Cookie owner = registerAndLogin("MAINTAINER");
        String project = createProject(owner, createOrganization(owner, "Atomic change"), "Checkout");
        AtomicReference<String> fixture = new AtomicReference<>("payments-v1.html");
        try (MockWebServer vendor = vendor(fixture)) {
            vendor.start(18089);
            var created = postJson("/api/v1/projects/" + project + "/watches", owner,
                    "{\"url\":\"%s\",\"mode\":\"WHOLE_PAGE\"}".formatted(vendor.url("/atomic")))
                    .andExpect(status().isCreated()).andExpect(jsonPath("$.baselineStatus").value("READY"));
            String sourceId = JsonPath.read(created.andReturn().getResponse().getContentAsString(), "$.sourceId");
            UUID source = UUID.fromString(sourceId);
            ImpactService target = AopTestUtils.getUltimateTargetObject(impactService);
            doThrow(new IllegalStateException("Impact write failed"))
                    .when(target).createImpacts(any(UUID.class), eq(source), anyList());

            fixture.set("payments-v2.html");
            check(source);

            assertThat(count("select count(*) from source_versions where source_id = ?", source)).isEqualTo(1);
            assertThat(count("select count(*) from change_events where source_id = ?", source)).isZero();
            assertThat(count("""
                    select count(*) from monitor_runs
                    where source_id = ? and outcome = 'FAILED_RETRYABLE' and error_code = 'INTERNAL_ERROR'
                    """, source)).isEqualTo(1);
        }
    }

    private static MockWebServer vendor(AtomicReference<String> fixture) {
        MockWebServer vendor = new MockWebServer();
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
        return vendor;
    }

    private long count(String sql, UUID source) {
        return jdbc.queryForObject(sql, Long.class, source);
    }

    private void dependency(Cookie owner, String project, String watch, String external, String section)
            throws Exception {
        postJson("/api/v1/projects/" + project + "/dependencies", owner, """
                {"watchId":"%s","externalId":"%s","sectionKey":%s,"objectType":"SERVICE","displayName":"Vendor client"}
                """.formatted(watch, external, section)).andExpect(status().isCreated());
    }

    private void check(UUID source) {
        jdbc.update("update sources set next_check_at = now() - interval '1 second' where id = ?", source);
        assertThat(monitor.runDueWork(Duration.ofSeconds(10), RunTrigger.TICK).sourcesProcessed()).isEqualTo(1);
    }
}
