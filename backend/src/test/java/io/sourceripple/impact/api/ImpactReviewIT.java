package io.sourceripple.impact.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.sourceripple.support.AbstractIntegrationTest;
import jakarta.servlet.http.Cookie;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;

class ImpactReviewIT extends AbstractIntegrationTest {

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void memberReviewerCanResolveAnImpactAndOtherTenantsCannotSeeIt() throws Exception {
        Cookie owner = registerAndLogin("MAINTAINER");
        String organization = createOrganization(owner, "Impact reviewers");
        String project = createProject(owner, organization, "Checkout");
        String email = uniqueEmail();
        register(email, PASSWORD, "REVIEWER").andExpect(status().isCreated());
        Cookie reviewer = sessionCookie(login(email, PASSWORD).andExpect(status().isOk()));
        UUID impactId = seed(UUID.fromString(organization), UUID.fromString(project));

        review(reviewer, impactId, "{\"status\":\"RESOLVED\"}").andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/impacts/{id}", impactId).cookie(reviewer)).andExpect(status().isNotFound());
        addMember(owner, organization, email).andExpect(status().isCreated());

        review(reviewer, impactId, "{\"status\":\"DISMISSED\",\"note\":\" \"}")
                .andExpect(status().isConflict()).andExpect(jsonPath("$.error").value("INVALID_TRANSITION"));
        review(reviewer, impactId, "{\"status\":\"RESOLVED\",\"note\":\" Updated the client \"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reviewStatus").value("RESOLVED"))
                .andExpect(jsonPath("$.reviewerNote").value("Updated the client"))
                .andExpect(jsonPath("$.reviewedBy").isNotEmpty())
                .andExpect(jsonPath("$.reviewedAt").isNotEmpty());
        review(reviewer, impactId, "{\"status\":\"NEW\"}").andExpect(status().isConflict());
        mvc.perform(get("/api/v1/projects/{id}/summary", project).cookie(owner))
                .andExpect(status().isOk()).andExpect(jsonPath("$.impactsByStatus.RESOLVED").value(1));
        mvc.perform(get("/api/v1/projects/{id}/impacts", project)
                        .param("status", "RESOLVED").param("confidence", "MATCHED")
                        .param("from", Instant.now().minusSeconds(600).toString()).cookie(reviewer))
                .andExpect(status().isOk()).andExpect(jsonPath("$.items[0].impactId").value(impactId.toString()));
    }

    private ResultActions review(Cookie session, UUID id, String body) throws Exception {
        return mvc.perform(patch("/api/v1/impacts/{id}", id).cookie(session).with(xsrf())
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private UUID seed(UUID organization, UUID project) {
        UUID source = UUID.randomUUID();
        UUID watch = UUID.randomUUID();
        UUID change = UUID.randomUUID();
        UUID dependency = UUID.randomUUID();
        UUID impact = UUID.randomUUID();
        jdbc.update("""
                insert into sources (id, organization_id, canonical_url, kind, status)
                values (?, ?, 'https://vendor.example/docs', 'HTML', 'ACTIVE')
                """, source, organization);
        jdbc.update("""
                insert into watches (id, project_id, source_id, mode, interval_hours, status, created_by, created_at)
                select ?, ?, ?, 'WHOLE_PAGE', 24, 'ACTIVE', owner_user_id, now() from organizations where id = ?
                """, watch, project, source, organization);
        jdbc.update("""
                insert into change_events (id, source_id, fingerprint, sections_changed, occurred_at)
                values (?, ?, repeat('a', 64), 1, now())
                """, change, source);
        jdbc.update("""
                insert into dependencies (id, watch_id, object_type, external_id, display_name, created_at)
                values (?, ?, 'SERVICE', 'checkout', 'Checkout service', now())
                """, dependency, watch);
        jdbc.update("""
                insert into impacts (id, change_event_id, dependency_id, project_id, match_confidence, review_status, created_at)
                values (?, ?, ?, ?, 'MATCHED', 'NEW', now())
                """, impact, change, dependency, project);
        return impact;
    }
}
