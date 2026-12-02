package io.sourceripple.source.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.sourceripple.support.AbstractIntegrationTest;
import jakarta.servlet.http.Cookie;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

class WatchReadIT extends AbstractIntegrationTest {

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void readsWatchesAndSummaryOnlyWithinTheOrganization() throws Exception {
        Cookie maintainer = registerAndLogin("MAINTAINER");
        UUID organizationId = UUID.fromString(createOrganization(maintainer, "Vendor watchers"));
        UUID projectId = UUID.fromString(createProject(maintainer, organizationId.toString(), "Checkout"));
        UUID sourceId = UUID.randomUUID();
        UUID watchId = UUID.randomUUID();
        jdbc.update("""
                insert into sources (id, organization_id, canonical_url, kind, status, last_error_code)
                values (?, ?, 'https://vendor.example/docs', 'HTML', 'ACTIVE', 'SOURCE_FETCH_FAILED')
                """, sourceId, organizationId);
        jdbc.update("""
                insert into watches (id, project_id, source_id, mode, interval_hours, status, created_by, created_at)
                select ?, ?, ?, 'WHOLE_PAGE', 24, 'ACTIVE', owner_user_id, now()
                from organizations where id = ?
                """, watchId, projectId, sourceId, organizationId);

        mvc.perform(get("/api/v1/projects/{id}/watches", projectId).cookie(maintainer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].watchId").value(watchId.toString()));
        mvc.perform(get("/api/v1/watches/{id}", watchId).cookie(maintainer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sourceId").value(sourceId.toString()))
                .andExpect(jsonPath("$.sectionKeys").isEmpty());
        mvc.perform(get("/api/v1/projects/{id}/summary", projectId).cookie(maintainer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.watchCount").value(1))
                .andExpect(jsonPath("$.failingSources").value(1));

        Cookie outsider = registerAndLogin("MAINTAINER");
        mvc.perform(get("/api/v1/projects/{id}/watches", projectId).cookie(outsider))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/watches/{id}", watchId).cookie(outsider))
                .andExpect(status().isNotFound());
    }
}
