package io.sourceripple.demo.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.sourceripple.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class DemoFixturesDisabledIT extends AbstractIntegrationTest {

    @Test
    void returnsNotFoundForDemoFixturesAndAdminToggleWhenDisabled() throws Exception {
        mvc.perform(get("/demo/vendor/payments")).andExpect(status().isNotFound());
        mvc.perform(get("/demo/vendor/nutrition")).andExpect(status().isNotFound());
        mvc.perform(get("/demo/vendor/feed.xml")).andExpect(status().isNotFound());

        var admin = createAdminAndLogin();
        mvc.perform(get("/api/v1/admin/demo/fixture").cookie(admin))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("NOT_FOUND"));

        mvc.perform(put("/api/v1/admin/demo/fixture")
                        .cookie(admin)
                        .with(xsrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"version\": \"v2\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("NOT_FOUND"));
    }
}
