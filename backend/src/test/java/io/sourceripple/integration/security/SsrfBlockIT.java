package io.sourceripple.integration.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.sourceripple.support.AbstractIntegrationTest;
import jakarta.servlet.http.Cookie;
import mockwebserver3.MockWebServer;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "sourceripple.fetch.allow-private-targets=false")
class SsrfBlockIT extends AbstractIntegrationTest {

    @Test
    void rejectsWatchOnLocalVendorWithoutSendingARequest() throws Exception {
        Cookie owner = registerAndLogin("MAINTAINER");
        String project = createProject(owner, createOrganization(owner, "Public vendors"), "Checkout");

        try (MockWebServer vendor = new MockWebServer()) {
            vendor.start(18089);
            postJson("/api/v1/projects/" + project + "/watches", owner,
                    "{\"url\":\"http://127.0.0.1:18089/docs\",\"mode\":\"WHOLE_PAGE\"}")
                    .andExpect(status().isUnprocessableContent())
                    .andExpect(jsonPath("$.error").value("SOURCE_FETCH_BLOCKED"));
            assertThat(vendor.getRequestCount()).isZero();
        }
    }
}
