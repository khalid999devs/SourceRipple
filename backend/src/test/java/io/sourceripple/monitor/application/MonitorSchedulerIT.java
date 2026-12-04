package io.sourceripple.monitor.application;

import static org.assertj.core.api.Assertions.assertThat;

import io.sourceripple.monitor.domain.model.RunTrigger;
import io.sourceripple.support.AbstractIntegrationTest;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import mockwebserver3.Dispatcher;
import mockwebserver3.MockResponse;
import mockwebserver3.MockWebServer;
import mockwebserver3.RecordedRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

class MonitorSchedulerIT extends AbstractIntegrationTest {

    @Autowired
    private MonitorScheduler scheduler;

    @Autowired
    private MonitorService monitor;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void claimsOnlyActiveDueUnleasedSourcesAndSkipsThemUntilReleased() throws Exception {
        UUID organization = organization();
        Instant now = Instant.now();
        UUID due = store(organization, "https://vendor.example/due", "ACTIVE", now.minusSeconds(120), null);
        store(organization, "https://vendor.example/future", "ACTIVE", now.plusSeconds(900), null);
        store(organization, "https://vendor.example/inactive", "INACTIVE", now.minusSeconds(120), null);
        store(organization, "https://vendor.example/leased", "ACTIVE", now.minusSeconds(120), now.plusSeconds(900));

        var claims = scheduler.claimDue(RunTrigger.SCHEDULED);
        var claim = claims.stream().filter(work -> work.sourceId().equals(due)).findFirst().orElseThrow();
        assertThat(claim.leaseUntil()).isAfter(now);
        assertThat(scheduler.claimDue(RunTrigger.SCHEDULED)).isEmpty();

        claims.forEach(work -> scheduler.releaseUnstarted(work, now.plusSeconds(30)));
        assertThat(scheduler.claimDue(RunTrigger.SCHEDULED)).isEmpty();
    }

    @Test
    void aDueRunPacesTheHostAndLeavesNoFakeAttemptForDeferredSources() throws Exception {
        UUID organization = organization();
        Instant now = Instant.now();
        try (MockWebServer vendor = new MockWebServer()) {
            vendor.setDispatcher(new Dispatcher() {
                @Override
                public MockResponse dispatch(RecordedRequest request) {
                    if (request.getUrl().encodedPath().equals("/robots.txt")) {
                        return new MockResponse.Builder().addHeader("Content-Type", "text/plain")
                                .body("User-agent: *\nDisallow: /private\n").build();
                    }
                    return new MockResponse.Builder().code(200).addHeader("Content-Type", "text/html")
                            .body("<main><h1>Documentation</h1><p>Body</p></main>").build();
                }
            });
            vendor.start(18089);
            UUID first = store(organization, vendor.url("/first").toString(), "ACTIVE", now.minusSeconds(120), null);
            UUID second = store(organization, vendor.url("/second").toString(), "ACTIVE", now.minusSeconds(60), null);

            var result = monitor.runDueWork(Duration.ofSeconds(10), RunTrigger.SCHEDULED);
            assertThat(result.sourcesProcessed()).isEqualTo(1);
            assertThat(jdbc.queryForObject(
                    "select outcome from monitor_runs where source_id = ?", String.class, first)).isEqualTo("BASELINE");
            assertThat(jdbc.queryForObject(
                    "select count(*) from monitor_runs where source_id = ?", Long.class, second)).isZero();
            assertThat(jdbc.queryForObject("select claimed_until is null and next_check_at > now() from sources where id = ?",
                    Boolean.class, second)).isTrue();
            jdbc.update("update sources set status = 'INACTIVE' where id in (?, ?)", first, second);
        }
    }

    private UUID organization() throws Exception {
        return UUID.fromString(createOrganization(registerAndLogin("MAINTAINER"), "Scheduler"));
    }

    private UUID store(UUID orgId, String url, String status, Instant due, Instant lease) {
        UUID id = UUID.randomUUID();
        jdbc.update("""
                insert into sources
                    (id, organization_id, canonical_url, kind, status, check_interval_seconds, next_check_at, claimed_until)
                values (?, ?, ?, 'HTML', ?, 3600, ?, ?)
                """, id, orgId, url, status, java.sql.Timestamp.from(due),
                lease == null ? null : java.sql.Timestamp.from(lease));
        return id;
    }
}
