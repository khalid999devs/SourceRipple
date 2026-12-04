package io.sourceripple.notify.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import io.sourceripple.notify.application.webhook.DeliveryService;
import io.sourceripple.support.AbstractIntegrationTest;
import jakarta.servlet.http.Cookie;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.concurrent.atomic.AtomicInteger;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import mockwebserver3.Dispatcher;
import mockwebserver3.MockResponse;
import mockwebserver3.MockWebServer;
import mockwebserver3.RecordedRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;

class WebhookDeliveryIT extends AbstractIntegrationTest {

    private final MockWebServer receiver = new MockWebServer();
    private final AtomicInteger hookCalls = new AtomicInteger();

    @Autowired
    private DeliveryService deliveries;

    @Autowired
    private JdbcTemplate jdbc;

    private Cookie maintainer;
    private String organizationId;
    private String projectId;

    @BeforeEach
    void setUp() throws Exception {
        maintainer = registerAndLogin("MAINTAINER");
        organizationId = createOrganization(maintainer, "Hooks");
        projectId = createProject(maintainer, organizationId, "Checkout");
        receiver.setDispatcher(new Receiver());
        receiver.start(18089);
    }

    @AfterEach
    void stop() {
        receiver.close();
    }

    @Test
    void failedAttemptIsRetriedWithTheSameEventIdAndAValidSignature() throws Exception {
        String created = createWebhook("{\"url\":\"%s\",\"eventTypes\":[\"impact.detected\"]}"
                .formatted(receiver.url("/hooks")));
        String id = JsonPath.read(created, "$.id");
        String secret = JsonPath.read(created, "$.secret");
        assertThat(secret).hasSize(43);

        postJson("/api/v1/webhooks/" + id + "/test", maintainer, "{}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("RETRYING"))
                .andExpect(jsonPath("$.attemptCount").value(1))
                .andExpect(jsonPath("$.lastResponseCode").value(500));
        RecordedRequest first = takeHook();

        jdbc.update("update webhook_deliveries set next_attempt_at = now() - interval '1 second'");
        assertThat(deliveries.dispatchDue(System.nanoTime() + 10_000_000_000L)).isEqualTo(1);
        RecordedRequest second = takeHook();

        mvc.perform(get("/api/v1/webhooks/{id}/deliveries", id).cookie(maintainer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].state").value("DELIVERED"))
                .andExpect(jsonPath("$.items[0].attemptCount").value(2))
                .andExpect(jsonPath("$.items[0].lastResponseCode").value(200));
        assertThat(second.getHeaders().get("X-SR-Event-Id")).isEqualTo(first.getHeaders().get("X-SR-Event-Id"))
                .startsWith("evt_");
        assertThat(second.getHeaders().get("X-SR-Signature")).isEqualTo(signature(secret,
                second.getHeaders().get("X-SR-Timestamp"), second.getBody().utf8()));
    }

    @Test
    void secretIsShownOnceAndOnlyMaintainersChangeEndpoints() throws Exception {
        String suppliedSecret = "a-receiver-chosen-secret-of-32-plus-chars";
        String created = createWebhook("{\"url\":\"%s\",\"eventTypes\":[\"impact.detected\"],\"secret\":\"%s\"}"
                .formatted(receiver.url("/hooks"), suppliedSecret));
        assertThat((String) JsonPath.read(created, "$.secret")).isEqualTo(suppliedSecret);
        String id = JsonPath.read(created, "$.id");

        mvc.perform(get("/api/v1/webhooks/{id}", id).cookie(maintainer))
                .andExpect(status().isOk()).andExpect(jsonPath("$.secret").doesNotExist());
        mvc.perform(get("/api/v1/projects/{id}/webhooks", projectId).cookie(maintainer))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        assertThat(jdbc.queryForObject("select encrypted_secret from webhook_endpoints where id = ?::uuid",
                String.class, id)).doesNotContain(suppliedSecret);

        Cookie reviewer = reviewerMember();
        mvc.perform(get("/api/v1/webhooks/{id}", id).cookie(reviewer)).andExpect(status().isOk());
        postJson("/api/v1/webhooks/" + id + "/test", reviewer, "{}").andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/webhooks/{id}", id).cookie(registerAndLogin("MAINTAINER")))
                .andExpect(status().isNotFound());

        postJson("/api/v1/projects/" + projectId + "/webhooks", maintainer,
                "{\"url\":\"%s\",\"eventTypes\":[\"everything\"]}".formatted(receiver.url("/hooks")))
                .andExpect(status().isBadRequest());
        mvc.perform(patch("/api/v1/webhooks/{id}", id).cookie(maintainer).with(xsrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"enabled\":false,\"eventTypes\":[\"source.changed\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(false))
                .andExpect(jsonPath("$.eventTypes[0]").value("source.changed"));
        mvc.perform(delete("/api/v1/webhooks/{id}", id).cookie(maintainer).with(xsrf()))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/webhooks/{id}", id).cookie(maintainer)).andExpect(status().isNotFound());
    }

    private String createWebhook(String body) throws Exception {
        return postJson("/api/v1/projects/" + projectId + "/webhooks", maintainer, body)
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
    }

    private Cookie reviewerMember() throws Exception {
        String email = uniqueEmail();
        register(email, PASSWORD, "REVIEWER").andExpect(status().isCreated());
        addMember(maintainer, organizationId, email).andExpect(status().isCreated());
        return sessionCookie(login(email, PASSWORD).andExpect(status().isOk()));
    }

    private RecordedRequest takeHook() throws InterruptedException {
        RecordedRequest request;
        do {
            request = receiver.takeRequest();
        } while (!request.getUrl().encodedPath().equals("/hooks"));
        return request;
    }

    private static String signature(String secret, String timestamp, String body) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return "v1=" + HexFormat.of().formatHex(mac.doFinal((timestamp + "." + body).getBytes(StandardCharsets.UTF_8)));
    }

    private final class Receiver extends Dispatcher {

        @Override
        public MockResponse dispatch(RecordedRequest request) {
            if (request.getUrl().encodedPath().equals("/robots.txt")) {
                return new MockResponse.Builder().addHeader("Content-Type", "text/plain")
                        .body("User-agent: *\nDisallow: /private\n").build();
            }
            int status = hookCalls.getAndIncrement() == 0 ? 500 : 200;
            return new MockResponse.Builder().code(status).build();
        }
    }
}
