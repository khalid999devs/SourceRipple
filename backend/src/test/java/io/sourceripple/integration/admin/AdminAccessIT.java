package io.sourceripple.integration.admin;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import io.sourceripple.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;

class AdminAccessIT extends AbstractIntegrationTest {

    @Test
    void maintainerIsForbiddenAndAdminCanListUsers() throws Exception {
        mvc.perform(get("/api/v1/admin/users").cookie(registerAndLogin("MAINTAINER")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("FORBIDDEN"));

        String email = uniqueEmail();
        register(email, PASSWORD, "REVIEWER").andExpect(status().isCreated());
        mvc.perform(get("/api/v1/admin/users").param("q", email).cookie(createAdminAndLogin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].email").value(email))
                .andExpect(jsonPath("$.items[0].roles[0]").value("REVIEWER"))
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.size").value(20));
    }

    private static String idOf(String json) {
        return idOf(json, "$.id");
    }

    private static String idOf(String json, String path) {
        return JsonPath.read(json, path);
    }
}
