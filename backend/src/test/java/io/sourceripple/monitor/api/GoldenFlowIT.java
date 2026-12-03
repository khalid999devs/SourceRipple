package io.sourceripple.monitor.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import io.sourceripple.demo.application.DemoSeeder;
import io.sourceripple.support.AbstractIntegrationTest;
import io.sourceripple.support.Fixtures;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingClass;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT, properties = {
    "server.port=18089",
    "sourceripple.public-base-url=http://127.0.0.1:18089",
    "sourceripple.demo.enabled=true",
    "sourceripple.demo.user-password=local-golden-test-password",
    "sourceripple.demo.webhook-secret=golden-flow-demo-receiver-secret"
})
@Import(GoldenFlowIT.FixtureBeforeV5.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class GoldenFlowIT extends AbstractIntegrationTest {

    @Autowired
    private DemoSeeder seeder;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void seededWorkspaceDetectsOnlyThePaymentsChangeAndFlagsTwoProjects() throws Exception {
        seeder.seed();
        assertThat(jdbc.queryForObject("select count(*) from organizations where name = 'Demo Org'", Long.class))
                .isEqualTo(1);
        assertThat(jdbc.queryForObject("select count(*) from watches", Long.class)).isEqualTo(3);
        assertThat(jdbc.queryForObject("select count(*) from dependencies", Long.class)).isEqualTo(3);
        assertThat(jdbc.queryForObject("select count(*) from sources", Long.class)).isEqualTo(2);
        assertThat(jdbc.queryForObject("select count(*) from webhook_endpoints", Long.class)).isEqualTo(1);

        var maintainer = sessionCookie(login("maintainer@demo.local", "local-golden-test-password")
                .andExpect(status().isOk()));
        var reviewer = sessionCookie(login("reviewer@demo.local", "local-golden-test-password")
                .andExpect(status().isOk()));
        var admin = createAdminAndLogin();
        UUID watch = jdbc.queryForObject("""
                select w.id from watches w join projects p on w.project_id = p.id where p.name = 'E-commerce'
                """, UUID.class);
        UUID source = jdbc.queryForObject("select source_id from watches where id = ?", UUID.class, watch);
        UUID fitness = jdbc.queryForObject("select id from projects where name = 'Fitness App'", UUID.class);
        assertThat(versions(source)).isEqualTo(1);

        mvc.perform(put("/api/v1/admin/demo/fixture").cookie(admin).with(xsrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"version\":\"v2\"}"))
                .andExpect(status().is2xxSuccessful());
        var result = postJson("/api/v1/watches/" + watch + "/check", maintainer, "{}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.outcome").value("CHANGED"));
        String change = JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.changeEventId");

        assertThat(versions(source)).isEqualTo(2);
        assertThat(jdbc.queryForObject("select count(*) from change_events where source_id = ?", Long.class, source))
                .isEqualTo(1);
        assertThat(jdbc.queryForList("""
                select d.external_id from impacts i join dependencies d on i.dependency_id = d.id
                where i.change_event_id = ? and i.review_status = 'NEW' and i.match_confidence = 'MATCHED'
                """, String.class, UUID.fromString(change))).containsExactlyInAnyOrder("payment-service", "checkout-module", "workout-planner");
        mvc.perform(get("/api/v1/changes/{id}", change).cookie(reviewer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sections.length()").value(1))
                .andExpect(jsonPath("$.sections[0].key").value("payments/parameters"));
        mvc.perform(get("/api/v1/projects/{id}/impacts", fitness).cookie(maintainer))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalItems").value(0));
        assertThat(jdbc.queryForObject("""
                select count(distinct project_id) from notifications
                where kind = 'IMPACT_DETECTED' and change_event_id = ?
                """, Long.class, UUID.fromString(change))).isEqualTo(2);
        assertThat(jdbc.queryForObject("select count(*) from notifications where project_id = ?", Long.class, fitness))
                .isZero();
        mvc.perform(get("/api/v1/notifications").cookie(reviewer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[?(@.kind == 'IMPACT_DETECTED')]").isNotEmpty());
        String eventId = jdbc.queryForObject("""
                select event_id from webhook_deliveries where change_event_id = ? and state = 'DELIVERED'
                  and event_type = 'impact.detected' and attempt_count = 1
                """, String.class, UUID.fromString(change));
        mvc.perform(get("/api/v1/admin/demo/receiver/events").cookie(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.eventId == '" + eventId + "')].signatureValid").value(true));

        jdbc.update("update monitor_runs set started_at = now() - interval '2 minutes' where trigger = 'MANUAL'");
        postJson("/api/v1/watches/" + watch + "/check", maintainer, "{}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.outcome").value("UNCHANGED"));
        assertThat(versions(source)).isEqualTo(2);
    }

    private Long versions(UUID source) {
        return jdbc.queryForObject("select count(*) from source_versions where source_id = ?", Long.class, source);
    }

    @RestController
    @ConditionalOnMissingClass("io.sourceripple.demo.api.DemoController")
    static class FixtureBeforeV5 {

        private final AtomicReference<String> fixture = new AtomicReference<>("v1");

        @PutMapping("/api/v1/admin/demo/fixture")
        void switchFixture(@RequestBody Map<String, String> request) {
            fixture.set(request.get("version"));
        }

        @GetMapping("/demo/vendor/payments")
        ResponseEntity<byte[]> payments() {
            return ResponseEntity.ok().contentType(MediaType.TEXT_HTML)
                    .body(Fixtures.read("payments-" + fixture.get() + ".html"));
        }

        @GetMapping(value = "/demo/vendor/nutrition", produces = MediaType.TEXT_HTML_VALUE)
        String nutrition() {
            return "<main><h1>Nutrition</h1><p>Key nutrients</p></main>";
        }
    }
}
