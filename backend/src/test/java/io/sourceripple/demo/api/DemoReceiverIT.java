package io.sourceripple.demo.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.sourceripple.support.AbstractIntegrationTest;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest(properties = {"sourceripple.demo.enabled=true", "sourceripple.demo.webhook-secret=receiver-test-key"})
class DemoReceiverIT extends AbstractIntegrationTest {

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void prepareSettings() {
        jdbc.execute("create table if not exists app_settings (key text primary key, value jsonb not null)");
        jdbc.update("delete from app_settings where key = 'demo.receiver.events'");
    }

    @Test
    void recordsVerificationAndDeduplicatesValidRetries() throws Exception {
        String body = "{\"name\":\"Café\"}";
        String now = Long.toString(Instant.now().getEpochSecond());
        String stale = Long.toString(Instant.now().minusSeconds(301).getEpochSecond());

        deliver("evt_1", now, signature(now, "{}"), body).andExpect(status().isUnauthorized());
        deliver("evt_1", now, signature(now, body), body).andExpect(status().isNoContent());
        deliver("evt_1", now, signature(now, body), body).andExpect(status().isNoContent());
        deliver("evt_2", stale, signature(stale, body), body).andExpect(status().isUnauthorized());

        String events = "/api/v1/admin/demo/receiver/events";
        mvc.perform(get(events).cookie(registerAndLogin("MAINTAINER"))).andExpect(status().isForbidden());
        mvc.perform(get(events).cookie(createAdminAndLogin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].verification").value("TIMESTAMP_OUTSIDE_WINDOW"))
                .andExpect(jsonPath("$[1].eventId").value("evt_1"))
                .andExpect(jsonPath("$[1].signatureValid").value(true));
    }

    private ResultActions deliver(String id, String time, String signature, String body) throws Exception {
        return mvc.perform(post("/demo/receiver")
                .header("X-SR-Event-Id", id)
                .header("X-SR-Timestamp", time)
                .header("X-SR-Signature", signature)
                .content(body.getBytes(StandardCharsets.UTF_8)));
    }

    private static String signature(String timestamp, String body) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec("receiver-test-key".getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return "v1=" + HexFormat.of().formatHex(mac.doFinal((timestamp + "." + body).getBytes(StandardCharsets.UTF_8)));
    }
}
