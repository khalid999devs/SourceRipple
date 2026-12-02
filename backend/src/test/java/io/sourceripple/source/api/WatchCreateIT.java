package io.sourceripple.source.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import io.sourceripple.support.AbstractIntegrationTest;
import jakarta.servlet.http.Cookie;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import mockwebserver3.Dispatcher;
import mockwebserver3.MockResponse;
import mockwebserver3.MockWebServer;
import mockwebserver3.RecordedRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;

class WatchCreateIT extends AbstractIntegrationTest {

    @Autowired
    private JdbcTemplate jdbc;

    private final MockWebServer vendor = new MockWebServer();
    private final AtomicInteger requests = new AtomicInteger();
    private final AtomicInteger responseCode = new AtomicInteger(200);
    private Cookie owner;
    private String organizationId;
    private String projectId;

    @BeforeEach
    void setUp() throws Exception {
        owner = registerAndLogin("MAINTAINER");
        organizationId = createOrganization(owner, "Source watches");
        projectId = createProject(owner, organizationId, "Checkout");
        vendor.setDispatcher(new VendorSite());
        vendor.start(18089);
    }

    @AfterEach
    void stop() {
        vendor.close();
    }

    @Test
    void storesOneBaselineForASharedSourceAndChecksConditionally() throws Exception {
        ResultActions first = create(owner, projectId, vendor.url("/docs").toString(), 6)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.baselineStatus").value("READY"));
        String watchId = field(first, "watchId");
        String sourceId = field(first, "sourceId");
        first.andExpect(header().string("Location", "/api/v1/watches/" + watchId));

        create(owner, projectId, vendor.url("/docs").toString(), 6)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("DUPLICATE_WATCH"));
        String otherProject = createProject(owner, organizationId, "Billing");
        create(owner, otherProject, vendor.url("/docs").toString(), 24)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sourceId").value(sourceId))
                .andExpect(jsonPath("$.baselineStatus").value("ALREADY_AVAILABLE"));
        assertThat(requests.get()).isEqualTo(1);

        postJson("/api/v1/watches/" + watchId + "/check", owner, "{}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.outcome").value("NOT_MODIFIED"));
        postJson("/api/v1/watches/" + watchId + "/check", owner, "{}")
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"));
        assertThat(requests.get()).isEqualTo(2);
        assertThat(jdbc.queryForObject("select count(*) from source_versions where source_id = ?", Long.class,
                UUID.fromString(sourceId))).isEqualTo(1L);
    }

    @Test
    void distinguishesRetryableAndPermanentBaselineFailures() throws Exception {
        responseCode.set(503);
        create(owner, projectId, vendor.url("/retry").toString(), 6)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.baselineStatus").value("FAILED"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.nextCheckAt").isNotEmpty());

        responseCode.set(404);
        ResultActions permanent = create(owner, projectId, vendor.url("/missing").toString(), 6)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.baselineStatus").value("FAILED"))
                .andExpect(jsonPath("$.status").value("ERROR"))
                .andExpect(jsonPath("$.nextCheckAt").isEmpty());

        String watch = "/api/v1/watches/" + field(permanent, "watchId");
        responseCode.set(200);
        postJson(watch + "/check", owner, "{}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.outcome").value("BASELINE"));
        mvc.perform(get(watch).cookie(owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void checksMembershipRoleIntervalAndProjectQuotaBeforeFetching() throws Exception {
        String url = vendor.url("/docs").toString();
        create(registerAndLogin("MAINTAINER"), projectId, url, 6).andExpect(status().isNotFound());
        create(registerAndLogin("REVIEWER"), projectId, url, 6).andExpect(status().isForbidden());
        create(owner, projectId, url, 0)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.error").value("INTERVAL_TOO_SHORT"));

        jdbc.update("""
                insert into sources (id, organization_id, canonical_url, kind, status)
                select gen_random_uuid(), ?, 'https://vendor.example/docs/' || n, 'HTML', 'INACTIVE'
                from generate_series(1, 20) n
                """, UUID.fromString(organizationId));
        jdbc.update("""
                insert into watches (id, project_id, source_id, mode, interval_hours, status, created_by, created_at)
                select gen_random_uuid(), ?, s.id, 'WHOLE_PAGE', 24, 'PAUSED', o.owner_user_id, now()
                from sources s join organizations o on o.id = s.organization_id where o.id = ?
                """, UUID.fromString(projectId), UUID.fromString(organizationId));
        create(owner, projectId, url, 6)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("QUOTA_EXCEEDED"));
        assertThat(requests.get()).isZero();
    }

    private ResultActions create(Cookie session, String project, String url, int interval) throws Exception {
        return postJson("/api/v1/projects/" + project + "/watches", session,
                """
                {"url":"%s","mode":"WHOLE_PAGE","intervalHours":%d}
                """.formatted(url, interval));
    }

    private static String field(ResultActions result, String key) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$." + key);
    }

    private final class VendorSite extends Dispatcher {

        @Override
        public MockResponse dispatch(RecordedRequest request) {
            if (request.getUrl().encodedPath().equals("/robots.txt")) {
                return new MockResponse.Builder().addHeader("Content-Type", "text/plain")
                        .body("User-agent: *\nDisallow: /private\n").build();
            }
            requests.incrementAndGet();
            if ("\"first\"".equals(request.getHeaders().get("If-None-Match"))) {
                return new MockResponse.Builder().code(304).build();
            }
            int status = responseCode.get();
            return new MockResponse.Builder().code(status)
                    .addHeader("Content-Type", "text/html")
                    .addHeader("ETag", "\"first\"")
                    .body("<html><body><main><h1>Vendor docs</h1><p>Payments</p></main></body></html>")
                    .build();
        }
    }
}
