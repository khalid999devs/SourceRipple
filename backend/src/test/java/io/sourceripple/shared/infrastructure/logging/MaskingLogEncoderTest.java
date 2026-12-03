package io.sourceripple.shared.infrastructure.logging;

import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.spi.LoggingEvent;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.core.env.Environment;
import org.springframework.mock.env.MockEnvironment;
import tools.jackson.databind.json.JsonMapper;

class MaskingLogEncoderTest {

    @Test
    void textMasksQuotedValuesHeadersAndFoldedValues() {
        String result = LogRedactor.text("""
                Authorization: Bearer private-header
                Cookie: SESSION=private-cookie; XSRF-TOKEN=private-xsrf
                X-SR-Signature: v1=private-signature
                X-SR-Tick-Token: private-tick
                 private-continuation
                {"password":"private password","secret":"private escaped\\\" value","result":"kept"}
                """);

        assertThat(result).doesNotContain("private").contains(
                "Authorization: [REDACTED]", "Cookie: [REDACTED]", "X-SR-Signature: [REDACTED]",
                "X-SR-Tick-Token: [REDACTED]",
                "{\"password\":\"[REDACTED]\",\"secret\":\"[REDACTED]\",\"result\":\"kept\"}");
    }

    @Test
    void structuredMaskingPreservesValidJsonAndRecursesThroughFields() {
        String result = LogRedactor.structured("""
                {"headers":[{"http.request.Authorization":"Bearer private-header"}],"status":200,
                 "message":"X-SR-Signature: private-signature\\nresult kept","Cookie":{"session":"private-cookie"}}
                """);
        var event = JsonMapper.builder().build().readTree(result);

        assertThat(result).doesNotContain("private");
        assertThat(event.path("headers").path(0).path("http.request.Authorization").asString()).isEqualTo("[REDACTED]");
        assertThat(event.path("Cookie").asString()).isEqualTo("[REDACTED]");
        assertThat(event.path("message").asString()).endsWith("result kept");
        assertThat(event.path("status").asInt()).isEqualTo(200);
    }

    @Test
    void configuredEncodersMaskConsoleMessagesAndStructuredFields() {
        LoggerContext context = new LoggerContext();
        context.putObject(Environment.class.getName(), new MockEnvironment());
        context.start();
        try {
            LoggingEvent event = new LoggingEvent(getClass().getName(), context.getLogger("test"), Level.INFO,
                    "Vendor request failed with password=private-message", null, null);
            event.setMDCPropertyMap(Map.of("X-SR-Tick-Token", "private-field", "requestId", "req-42"));

            assertThat(encode(context, event, "")).doesNotContain("private").contains("password=[REDACTED]");
            String structured = encode(context, event, "ecs");
            var json = JsonMapper.builder().build().readTree(structured);
            assertThat(structured).doesNotContain("private");
            assertThat(json.path("X-SR-Tick-Token").asString()).isEqualTo("[REDACTED]");
            assertThat(json.path("requestId").asString()).isEqualTo("req-42");
        } finally {
            context.stop();
        }
    }

    private static String encode(LoggerContext context, LoggingEvent event, String format) {
        var encoder = new MaskingLogEncoder();
        encoder.setContext(context);
        encoder.setPattern("%msg%n");
        encoder.setFormat(format);
        encoder.start();
        try {
            return new String(encoder.encode(event), StandardCharsets.UTF_8);
        } finally {
            encoder.stop();
        }
    }
}
