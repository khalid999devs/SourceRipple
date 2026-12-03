package io.sourceripple.monitor.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.sourceripple.support.AbstractIntegrationTest;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import mockwebserver3.Dispatcher;
import mockwebserver3.MockResponse;
import mockwebserver3.MockWebServer;
import mockwebserver3.RecordedRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest(properties = "sourceripple.tick-token=test-scheduler-only")
class SchedulerTickIT extends AbstractIntegrationTest {

    private static final String PATH = "/internal/scheduler/tick";
    private static final String HEADER = "X-SR-Tick-Token";
    private static final String TOKEN = "test-scheduler-only";

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void requiresTheTokenAndRejectsAnOverlappingTick() throws Exception {
        var owner = registerAndLogin("MAINTAINER");
        UUID organization = UUID.fromString(createOrganization(owner, "External scheduler"));
        mvc.perform(post(PATH).cookie(owner).with(xsrf()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHENTICATED"));
        mvc.perform(post(PATH).header(HEADER, "incorrect")).andExpect(status().isUnauthorized());
        mvc.perform(post(PATH).header(HEADER, TOKEN, "incorrect")).andExpect(status().isUnauthorized());

        CountDownLatch entered = new CountDownLatch(1);
        CountDownLatch finish = new CountDownLatch(1);
        try (var executor = Executors.newVirtualThreadPerTaskExecutor(); var vendor = new MockWebServer()) {
            vendor.setDispatcher(new Dispatcher() {
                @Override
                public MockResponse dispatch(RecordedRequest request) throws InterruptedException {
                    if (request.getUrl().encodedPath().equals("/robots.txt")) {
                        return new MockResponse.Builder().addHeader("Content-Type", "text/plain")
                                .body("User-agent: *\nDisallow: /private\n").build();
                    }
                    entered.countDown();
                    if (!finish.await(10, TimeUnit.SECONDS)) {
                        return new MockResponse.Builder().code(504).build();
                    }
                    return new MockResponse.Builder().code(200).addHeader("Content-Type", "text/html")
                            .body("<main><h1>Vendor docs</h1><p>Checkout</p></main>").build();
                }
            });
            vendor.start(18089);
            UUID source = UUID.randomUUID();
            jdbc.update("""
                    insert into sources (id, organization_id, canonical_url, kind, status, check_interval_seconds, next_check_at)
                    values (?, ?, ?, 'HTML', 'ACTIVE', 3600, now() - interval '1 hour')
                    """, source, organization, vendor.url("/tick").toString());

            var first = executor.submit(() -> mvc.perform(post(PATH).header(HEADER, TOKEN)));
            try {
                assertThat(entered.await(8, TimeUnit.SECONDS)).isTrue();
                mvc.perform(post(PATH).header(HEADER, TOKEN))
                        .andExpect(status().isConflict())
                        .andExpect(jsonPath("$.error").value("TICK_IN_PROGRESS"));
            } finally {
                finish.countDown();
            }
            first.get(8, TimeUnit.SECONDS)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.sourcesProcessed").value(1))
                    .andExpect(jsonPath("$.deliveriesAttempted").value(0))
                    .andExpect(jsonPath("$.remainingDue").value(0));
            assertThat(jdbc.queryForObject("select trigger from monitor_runs where source_id = ?", String.class, source))
                    .isEqualTo("TICK");
        }
    }
}
