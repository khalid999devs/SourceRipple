package io.sourceripple.impact.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import io.sourceripple.support.AbstractIntegrationTest;
import jakarta.servlet.http.Cookie;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;

class DependencyCrudIT extends AbstractIntegrationTest {

    @Autowired
    private JdbcTemplate jdbc;

    private Cookie owner;
    private String organization;
    private String project;
    private UUID watch;

    @BeforeEach
    void setUp() throws Exception {
        owner = registerAndLogin("MAINTAINER");
        organization = createOrganization(owner, "Dependencies");
        project = createProject(owner, organization, "Checkout");
        UUID org = UUID.fromString(organization);
        UUID source = UUID.randomUUID();
        UUID version = UUID.randomUUID();
        watch = UUID.randomUUID();
        jdbc.update("""
                insert into sources (id, organization_id, canonical_url, kind, status)
                values (?, ?, 'https://vendor.example/docs', 'HTML', 'ACTIVE')
                """, source, org);
        jdbc.update("""
                insert into watches (id, project_id, source_id, mode, interval_hours, status, created_by, created_at)
                select ?, ?, ?, 'WHOLE_PAGE', 24, 'ACTIVE', owner_user_id, now() from organizations where id = ?
                """, watch, UUID.fromString(project), source, org);
        jdbc.update("""
                insert into source_versions (id, source_id, fetched_at, content_sha256, normalized_text, byte_count, http_status)
                values (?, ?, now(), repeat('a', 64), 'Payments', 8, 200)
                """, version, source);
        jdbc.update("""
                insert into source_sections (id, version_id, position, stable_key, title, body_text, section_sha256)
                values (?, ?, 0, 'payments/parameters', 'Parameters', 'Payments', repeat('b', 64))
                """, UUID.randomUUID(), version);
    }

    @Test
    void createsReadsUpdatesAndDeletesProjectDependencies() throws Exception {
        String list = "/api/v1/projects/" + project + "/dependencies";
        String body = request("payments/parameters", "{}");
        var created = postJson(list, owner, body)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.sectionKey").value("payments/parameters"));
        String id = JsonPath.read(created.andReturn().getResponse().getContentAsString(), "$.dependencyId");
        String detail = "/api/v1/dependencies/" + id;
        created.andExpect(header().string("Location", detail));
        mvc.perform(get(list).cookie(owner)).andExpect(status().isOk()).andExpect(jsonPath("$.totalItems").value(1));
        mvc.perform(get(detail).cookie(owner)).andExpect(status().isOk());
        postJson(list, owner, body).andExpect(status().isConflict());

        mvc.perform(put(detail).cookie(owner).with(xsrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(request(null, "{\"team\":\"checkout\"}")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sectionKey").isEmpty())
                .andExpect(jsonPath("$.metadata.team").value("checkout"));
        mvc.perform(delete(detail).cookie(owner).with(xsrf())).andExpect(status().isNoContent());
        mvc.perform(get(detail).cookie(owner)).andExpect(status().isNotFound());

        var cascaded = postJson(list, owner, body).andExpect(status().isCreated());
        String cascadedId = JsonPath.read(cascaded.andReturn().getResponse().getContentAsString(), "$.dependencyId");
        mvc.perform(delete("/api/v1/watches/{id}", watch).cookie(owner).with(xsrf()))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/dependencies/{id}", cascadedId).cookie(owner)).andExpect(status().isNotFound());
    }

    @Test
    void validatesSectionMetadataAndProjectOwnership() throws Exception {
        String list = "/api/v1/projects/" + project + "/dependencies";
        postJson(list, owner, request("missing/section", "{}"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.error").value("SECTION_NOT_FOUND"));
        postJson(list, owner, request(null, "{\"detail\":\"" + "é".repeat(2200) + "\"}"))
                .andExpect(status().isBadRequest());

        String otherProject = createProject(owner, organization, "Billing");
        postJson("/api/v1/projects/" + otherProject + "/dependencies", owner, request(null, "{}"))
                .andExpect(status().isNotFound());
        mvc.perform(get(list).cookie(registerAndLogin("MAINTAINER"))).andExpect(status().isNotFound());
        postJson(list, registerAndLogin("REVIEWER"), request(null, "{}")).andExpect(status().isForbidden());
    }

    private String request(String sectionKey, String metadata) {
        String section = sectionKey == null ? "null" : "\"" + sectionKey + "\"";
        return """
                {"watchId":"%s","sectionKey":%s,"objectType":"SERVICE","externalId":"checkout",
                 "displayName":"Checkout service","metadata":%s}
                """.formatted(watch, section, metadata);
    }
}
