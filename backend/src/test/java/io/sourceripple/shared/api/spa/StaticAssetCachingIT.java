package io.sourceripple.shared.api.spa;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.sourceripple.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;

class StaticAssetCachingIT extends AbstractIntegrationTest {

    @Test
    void hashedAssetsAreCachedForAYear() throws Exception {
        mvc.perform(get("/assets/probe-3f9a1c.js"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "max-age=31536000, public, immutable"));
    }

    @Test
    void apiResponsesStayUncached() throws Exception {
        mvc.perform(get("/api/v1/auth/me")).andExpect(header().string("Cache-Control", containsString("no-store")));
    }
}
