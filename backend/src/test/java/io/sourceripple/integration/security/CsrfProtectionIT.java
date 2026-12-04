package io.sourceripple.integration.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.sourceripple.support.AbstractIntegrationTest;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;

class CsrfProtectionIT extends AbstractIntegrationTest {

    @Test
    void writeWithoutTheXsrfHeaderIsForbidden() throws Exception {
        Cookie session = registerAndLogin("MAINTAINER");

        mvc.perform(post("/api/v1/auth/logout").cookie(session))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("FORBIDDEN"));
        mvc.perform(get("/api/v1/auth/me").cookie(session)).andExpect(status().isOk());
    }

}
