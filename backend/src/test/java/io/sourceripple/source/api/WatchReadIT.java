package io.sourceripple.source.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.sourceripple.support.AbstractIntegrationTest;
import jakarta.servlet.http.Cookie;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;

class WatchReadIT extends AbstractIntegrationTest {

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void archiveAndDeleteRecomputeTheSharedSourceSchedule() throws Exception {
        Cookie maintainer = registerAndLogin("MAINTAINER");
        String organizationId = createOrganization(maintainer, "Shared sources");
        UUID firstProject = UUID.fromString(createProject(maintainer, organizationId, "Checkout"));
        UUID secondProject = UUID.fromString(createProject(maintainer, organizationId, "Billing"));
        UUID sourceId = UUID.randomUUID();
        jdbc.update("""
                insert into sources (id, organization_id, canonical_url, kind, status, check_interval_seconds, next_check_at)
                values (?, ?, 'https://vendor.example/shared', 'HTML', 'ACTIVE', 21600, now())
                """, sourceId, UUID.fromString(organizationId));
        UUID firstWatch = storeWatch(firstProject, sourceId, 6);
        UUID secondWatch = storeWatch(secondProject, sourceId, 24);

        mvc.perform(delete("/api/v1/projects/{id}", firstProject).cookie(maintainer).with(xsrf()))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/watches/{id}", firstWatch).cookie(maintainer))
                .andExpect(jsonPath("$.status").value("PAUSED"));
        assertThat(jdbc.queryForObject(
                "select check_interval_seconds from sources where id = ?", Long.class, sourceId)).isEqualTo(86400L);

        update(maintainer, firstWatch, "{\"status\":\"ACTIVE\"}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("INVALID_TRANSITION"));
        update(maintainer, secondWatch, "{\"intervalHours\":0}")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.error").value("INTERVAL_TOO_SHORT"));
        update(maintainer, secondWatch,
                        "{\"name\":\" Billing docs \",\"intervalHours\":12,\"notifyOnChange\":false,\"mode\":\"SECTIONS\",\"sectionKeys\":[\"billing\"]}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Billing docs"))
                .andExpect(jsonPath("$.notifyOnChange").value(false))
                .andExpect(jsonPath("$.sectionKeys[0]").value("billing"));
        assertThat(jdbc.queryForObject(
                "select check_interval_seconds from sources where id = ?", Long.class, sourceId)).isEqualTo(43200L);

        update(maintainer, secondWatch, "{\"status\":\"PAUSED\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAUSED"));
        update(maintainer, secondWatch, "{\"status\":\"ACTIVE\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));
        mvc.perform(delete("/api/v1/watches/{id}", secondWatch).cookie(maintainer).with(xsrf()))
                .andExpect(status().isNoContent());
        assertThat(jdbc.queryForObject("select status from sources where id = ?", String.class, sourceId))
                .isEqualTo("INACTIVE");
    }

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
        UUID versionId = storeHistory(sourceId);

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
        mvc.perform(get("/api/v1/watches/{id}/versions", watchId).param("size", "1").cookie(maintainer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(2))
                .andExpect(jsonPath("$.items[0].versionId").value(versionId.toString()));
        mvc.perform(get("/api/v1/watches/{id}/runs", watchId).cookie(maintainer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].outcome").value("CHANGED"));
        mvc.perform(get("/api/v1/watches/{id}/sections", watchId).cookie(maintainer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].key").value("payments"));

        Cookie outsider = registerAndLogin("MAINTAINER");
        mvc.perform(get("/api/v1/projects/{id}/watches", projectId).cookie(outsider))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/watches/{id}", watchId).cookie(outsider))
                .andExpect(status().isNotFound());
        for (String path : new String[] {"versions", "runs", "sections"}) {
            mvc.perform(get("/api/v1/watches/{id}/{path}", watchId, path).cookie(outsider))
                    .andExpect(status().isNotFound());
        }
    }

    private UUID storeHistory(UUID sourceId) {
        UUID olderId = UUID.randomUUID();
        UUID latestId = UUID.randomUUID();
        jdbc.update("""
                insert into source_versions
                    (id, source_id, fetched_at, title, content_sha256, normalized_text, byte_count, http_status)
                values (?, ?, now() - interval '1 hour', 'Old docs', repeat('a', 64), 'Old', 3, 200),
                       (?, ?, now(), 'Docs', repeat('b', 64), 'Payments', 8, 200)
                """, olderId, sourceId, latestId, sourceId);
        jdbc.update("""
                insert into source_sections (id, version_id, position, stable_key, title, body_text, section_sha256)
                values (?, ?, 0, 'payments', 'Payments', 'Payment docs', repeat('c', 64))
                """, UUID.randomUUID(), latestId);
        jdbc.update("""
                insert into monitor_runs (id, source_id, trigger, started_at, finished_at, outcome)
                values (?, ?, 'SCHEDULED', now(), now(), 'CHANGED')
                """, UUID.randomUUID(), sourceId);

        return latestId;
    }

    private UUID storeWatch(UUID projectId, UUID sourceId, int intervalHours) {
        UUID watchId = UUID.randomUUID();
        jdbc.update("""
                insert into watches (id, project_id, source_id, mode, interval_hours, status, created_by, created_at)
                select ?, p.id, ?, 'WHOLE_PAGE', ?, 'ACTIVE', o.owner_user_id, now()
                from projects p join organizations o on o.id = p.organization_id where p.id = ?
                """, watchId, sourceId, intervalHours, projectId);

        return watchId;
    }

    private org.springframework.test.web.servlet.ResultActions update(Cookie session, UUID watchId, String body)
            throws Exception {
        return mvc.perform(patch("/api/v1/watches/{id}", watchId)
                .cookie(session)
                .with(xsrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }
}
