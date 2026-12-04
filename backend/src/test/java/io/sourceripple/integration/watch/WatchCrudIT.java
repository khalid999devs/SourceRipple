package io.sourceripple.integration.watch;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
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
import org.springframework.test.web.servlet.ResultActions;

class WatchCrudIT extends AbstractIntegrationTest {

    @Autowired
    private JdbcTemplate jdbc;

    private Cookie owner;
    private String organization;
    private String project;
    private String watch;

    // The watch is inserted directly, so these tests never fetch a real web page.
    @BeforeEach
    void setUp() throws Exception {
        owner = registerAndLogin("MAINTAINER");
        organization = createOrganization(owner, "Watches");
        project = createProject(owner, organization, "Checkout");

        UUID source = UUID.randomUUID();
        UUID watchId = UUID.randomUUID();
        jdbc.update("""
                insert into sources (id, organization_id, canonical_url, kind, status)
                values (?, ?, 'https://vendor.example/payments', 'HTML', 'ACTIVE')
                """, source, UUID.fromString(organization));
        jdbc.update("""
                insert into watches (id, project_id, source_id, mode, interval_hours, status, created_by, created_at)
                select ?, ?, ?, 'WHOLE_PAGE', 24, 'ACTIVE', owner_user_id, now() from organizations where id = ?
                """, watchId, UUID.fromString(project), source, UUID.fromString(organization));
        watch = watchId.toString();
    }

    @Test
    void listsReadsUpdatesAndDeletesAWatch() throws Exception {
        mvc.perform(get("/api/v1/projects/" + project + "/watches").cookie(owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].watchId").value(watch));

        mvc.perform(get("/api/v1/watches/" + watch).cookie(owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.canonicalUrl").value("https://vendor.example/payments"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        update(owner, "{\"name\": \"Payments docs\", \"intervalHours\": 12, \"status\": \"PAUSED\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Payments docs"))
                .andExpect(jsonPath("$.intervalHours").value(12))
                .andExpect(jsonPath("$.status").value("PAUSED"));

        update(owner, "{\"status\": \"ACTIVE\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        mvc.perform(delete("/api/v1/watches/" + watch).with(xsrf()).cookie(owner))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/watches/" + watch).cookie(owner))
                .andExpect(status().isNotFound());
    }

    @Test
    void historyEndpointsAreEmptyBeforeTheFirstCheck() throws Exception {
        mvc.perform(get("/api/v1/watches/" + watch + "/versions").cookie(owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(0));

        mvc.perform(get("/api/v1/watches/" + watch + "/runs").cookie(owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(0));

        mvc.perform(get("/api/v1/watches/" + watch + "/sections").cookie(owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void invalidInputAndUnknownStatusAreRejected() throws Exception {
        postJson("/api/v1/projects/" + project + "/watches", owner, "{\"mode\": \"WHOLE_PAGE\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_FAILED"));

        update(owner, "{\"status\": \"ERROR\"}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("INVALID_TRANSITION"));
    }

    @Test
    void reviewerCanReadButNotDeleteAndOutsidersSeeNotFound() throws Exception {
        String reviewerEmail = uniqueEmail();
        register(reviewerEmail, PASSWORD, "REVIEWER").andExpect(status().isCreated());
        addMember(owner, organization, reviewerEmail).andExpect(status().isCreated());
        Cookie reviewer = sessionCookie(login(reviewerEmail, PASSWORD).andExpect(status().isOk()));

        mvc.perform(get("/api/v1/watches/" + watch).cookie(reviewer)).andExpect(status().isOk());
        mvc.perform(delete("/api/v1/watches/" + watch).with(xsrf()).cookie(reviewer))
                .andExpect(status().isForbidden());

        Cookie outsider = registerAndLogin("MAINTAINER");
        mvc.perform(get("/api/v1/watches/" + watch).cookie(outsider)).andExpect(status().isNotFound());
    }

    private ResultActions update(Cookie session, String json) throws Exception {
        return mvc.perform(patch("/api/v1/watches/" + watch)
                .with(xsrf())
                .cookie(session)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }
}
