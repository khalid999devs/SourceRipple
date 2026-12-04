package io.sourceripple.identity.api.access;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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

class TenantIsolationIT extends AbstractIntegrationTest {

    @Autowired
    private JdbcTemplate jdbc;

    private Cookie outsider;
    private String projectId;
    private UUID watchId;
    private UUID impactId;

    @BeforeEach
    void setUp() throws Exception {
        Cookie owner = registerAndLogin("MAINTAINER");
        String organizationId = createOrganization(owner, "Tenant A");
        projectId = createProject(owner, organizationId, "Checkout");
        seed(UUID.fromString(organizationId), UUID.fromString(projectId));

        outsider = registerAndLogin("MAINTAINER");
        createOrganization(outsider, "Tenant B");
    }

    @Test
    void anotherOrganizationsProjectLooksMissing() throws Exception {
        mvc.perform(get("/api/v1/projects/{id}", projectId).cookie(outsider))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.error").value("NOT_FOUND"));
        mvc.perform(get("/api/v1/projects/{id}/watches", projectId).cookie(outsider))
                .andExpect(status().isNotFound());
        postJson("/api/v1/projects/" + projectId + "/watches", outsider,
                "{\"url\":\"https://vendor.example/docs\",\"mode\":\"WHOLE_PAGE\",\"intervalHours\":24}")
                .andExpect(status().isNotFound());
    }

    @Test
    void anotherOrganizationsWatchLooksMissing() throws Exception {
        mvc.perform(get("/api/v1/watches/{id}", watchId).cookie(outsider)).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/watches/{id}/sections", watchId).cookie(outsider)).andExpect(status().isNotFound());
        postJson("/api/v1/watches/" + watchId + "/check", outsider, "{}").andExpect(status().isNotFound());
    }

    @Test
    void anotherOrganizationsImpactLooksMissing() throws Exception {
        mvc.perform(get("/api/v1/impacts/{id}", impactId).cookie(outsider)).andExpect(status().isNotFound());
        mvc.perform(patch("/api/v1/impacts/{id}", impactId).cookie(outsider).with(xsrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"RESOLVED\",\"note\":\"x\"}"))
                .andExpect(status().isNotFound());
    }

    private void seed(UUID organization, UUID project) {
        UUID source = UUID.randomUUID();
        UUID change = UUID.randomUUID();
        UUID dependency = UUID.randomUUID();
        watchId = UUID.randomUUID();
        impactId = UUID.randomUUID();
        jdbc.update("""
                insert into sources (id, organization_id, canonical_url, kind, status)
                values (?, ?, 'https://vendor.example/docs', 'HTML', 'ACTIVE')
                """, source, organization);
        jdbc.update("""
                insert into watches (id, project_id, source_id, mode, interval_hours, status, created_by, created_at)
                select ?, ?, ?, 'WHOLE_PAGE', 24, 'ACTIVE', owner_user_id, now() from organizations where id = ?
                """, watchId, project, source, organization);
        jdbc.update("""
                insert into change_events (id, source_id, fingerprint, sections_changed, occurred_at)
                values (?, ?, ?, 1, now())
                """, change, source, (change.toString() + source).replace("-", "").substring(0, 64));
        jdbc.update("""
                insert into dependencies (id, watch_id, object_type, external_id, display_name, created_at)
                values (?, ?, 'SERVICE', 'checkout', 'Checkout service', now())
                """, dependency, watchId);
        jdbc.update("""
                insert into impacts (id, change_event_id, dependency_id, project_id, match_confidence, review_status, created_at)
                values (?, ?, ?, ?, 'MATCHED', 'NEW', now())
                """, impactId, change, dependency, project);
    }
}
