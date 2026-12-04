package io.sourceripple.integration.exception;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import io.sourceripple.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.ResultActions;

class ErrorEnvelopeIT extends AbstractIntegrationTest {

    @Test
    void badRequestHasTheEnvelopeAndMatchingRequestId() throws Exception {
        expectEnvelope(register("not-an-email", "short", "MAINTAINER"), 400, "VALIDATION_FAILED");
    }

    private static void expectEnvelope(ResultActions result, int status, String error) throws Exception {
        result.andExpect(status().is(status))
                .andExpect(jsonPath("$.error").value(error))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.retryable").isBoolean())
                .andExpect(jsonPath("$.fieldErrors").isArray());
        MockHttpServletResponse response = result.andReturn().getResponse();
        String requestId = JsonPath.read(response.getContentAsString(), "$.requestId");
        assertThat(requestId).startsWith("req_").isEqualTo(response.getHeader("X-Request-Id"));
    }
}
