package io.sourceripple.admin.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.sourceripple.support.AbstractIntegrationTest;
import jakarta.servlet.http.Cookie;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;

class AdminMonitoringIT extends AbstractIntegrationTest {

    @Autowired
    private JdbcTemplate jdbc;

    private Cookie admin;
    private Cookie maintainer;
    private UUID source;
    private UUID watch;

    @BeforeEach
    void setUp() throws Exception {
        admin = createAdminAndLogin();
        maintainer = registerAndLogin("MAINTAINER");
        String organization = createOrganization(maintainer, "Admin view");
        String project = createProject(maintainer, organization, "Checkout");
        source = UUID.randomUUID();
        watch = UUID.randomUUID();
        jdbc.update("""
                insert into sources (id, organization_id, canonical_url, kind, status, consecutive_failures,
                  last_error_code)
                values (?, ?::uuid, ?, 'HTML', 'ACTIVE', 3, 'SOURCE_FETCH_FAILED')
                """, source, organization, "https://down.example/" + source);
        jdbc.update("""
                insert into watches (id, project_id, source_id, mode, interval_hours, status, created_by, created_at)
                select ?, ?::uuid, ?, 'WHOLE_PAGE', 24, 'ACTIVE', owner_user_id, now()
                from organizations where id = ?::uuid
                """, watch, project, source, organization);
        jdbc.update("""
                insert into monitor_runs (id, source_id, trigger, started_at, finished_at, outcome, http_status,
                  error_code, duration_ms, bytes)
                values (?, ?, 'SCHEDULED', now(), now(), 'FAILED_RETRYABLE', 503, 'SOURCE_FETCH_FAILED', 120, 0)
                """, UUID.randomUUID(), source);
    }

    @Test
    void adminSeesRunsAndFailingSourcesAcrossOrganizations() throws Exception {
        mvc.perform(get("/api/v1/admin/monitor-runs").param("outcome", "failed_retryable")
                        .param("sourceId", source.toString()).cookie(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].httpStatus").value(503))
                .andExpect(jsonPath("$.items[0].organization").value("Admin view"));
        mvc.perform(get("/api/v1/admin/monitor-runs").param("outcome", "EXPLODED").cookie(admin))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/admin/sources").param("status", "FAILING").param("size", "100").cookie(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[?(@.id == '" + source + "')].consecutiveFailures").value(3))
                .andExpect(jsonPath("$.items[?(@.id == '" + source + "')].watchCount").value(1));
        mvc.perform(get("/api/v1/admin/stats").cookie(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.users").isNumber())
                .andExpect(jsonPath("$.activeWatches").isNumber())
                .andExpect(jsonPath("$.checksLast24h").isNumber());

        mvc.perform(get("/api/v1/admin/monitor-runs").cookie(maintainer)).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/admin/stats").cookie(maintainer)).andExpect(status().isForbidden());
    }

    @Test
    void adminPauseCannotBeLiftedByTheMaintainer() throws Exception {
        postJson("/api/v1/admin/watches/" + watch + "/pause", admin, "{}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PAUSED_BY_ADMIN"));

        setStatus("ACTIVE").andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("INVALID_TRANSITION"));
        postJson("/api/v1/admin/watches/" + watch + "/resume", maintainer, "{}").andExpect(status().isForbidden());

        postJson("/api/v1/admin/watches/" + watch + "/resume", admin, "{}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ACTIVE"));
        postJson("/api/v1/admin/watches/" + watch + "/resume", admin, "{}").andExpect(status().isConflict());
        mvc.perform(post("/api/v1/admin/watches/{id}/pause", UUID.randomUUID()).cookie(admin).with(xsrf()))
                .andExpect(status().isNotFound());
    }

    private ResultActions setStatus(String value) throws Exception {
        return mvc.perform(patch("/api/v1/watches/{id}", watch).cookie(maintainer).with(xsrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"" + value + "\"}"));
    }
}
