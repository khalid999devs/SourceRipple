package io.sourceripple;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.modelcontextprotocol.server.McpSyncServer;
import io.sourceripple.integration.application.McpTools;
import io.sourceripple.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;

/** The switched-off features stay off unless their flag is set; the rest of the API is untouched. */
@SpringBootTest(properties = {
        "sourceripple.features.mcp-tools=false",
        "sourceripple.features.admin-monitoring=false",
        "sourceripple.features.webhook-test=false"})
class FeatureSwitchesIT extends AbstractIntegrationTest {

    @Autowired
    private ApplicationContext context;

    @Test
    void mcpServerAndToolsAreNotStarted() {
        assertThat(context.getBeanNamesForType(McpTools.class)).isEmpty();
        assertThat(context.getBeanNamesForType(McpSyncServer.class)).isEmpty();
    }

    @Test
    void apiDocsLeaveOutTheSwitchedOffEndpoints() throws Exception {
        mvc.perform(get("/v3/api-docs/api"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/admin/monitor-runs']").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/v1/admin/stats']").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/v1/admin/sources']").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/v1/admin/watches/{watchId}/pause']").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/v1/webhooks/{id}/test']").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/v1/admin/users']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/webhooks/{id}']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/projects/{projectId}/api-keys']").exists());
    }
}
