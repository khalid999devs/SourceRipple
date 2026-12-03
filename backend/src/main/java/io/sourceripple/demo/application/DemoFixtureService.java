package io.sourceripple.demo.application;

import io.sourceripple.shared.api.ErrorCode;
import io.sourceripple.shared.api.error.status.BadRequestException;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

@Service
@ConditionalOnProperty(name = "sourceripple.demo.enabled", havingValue = "true")
public class DemoFixtureService {

    static final String FIXTURE_VERSION_KEY = "demo.fixture.version";
    private static final String DEFAULT_VERSION = "v1";
    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final JdbcTemplate jdbc;

    public DemoFixtureService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public String currentVersion() {
        List<String> versions = jdbc.query(
                "SELECT value ->> 'version' FROM app_settings WHERE key = ?",
                (rs, rowNum) -> rs.getString(1),
                FIXTURE_VERSION_KEY);
        if (versions.isEmpty()) {
            return DEFAULT_VERSION;
        }
        String stored = versions.getFirst();
        return "v2".equals(stored) ? "v2" : DEFAULT_VERSION;
    }

    @Transactional
    public String setVersion(String version) {
        String normalized = normalizeVersion(version);
        String payload = JSON.writeValueAsString(Map.of("version", normalized));
        jdbc.update(
                """
                INSERT INTO app_settings (key, value, updated_at)
                VALUES (?, CAST(? AS jsonb), now())
                ON CONFLICT (key) DO UPDATE SET value = EXCLUDED.value, updated_at = now()
                """,
                FIXTURE_VERSION_KEY,
                payload);
        return normalized;
    }

    public String loadTemplate(String filename) {
        String version = currentVersion();
        ClassPathResource resource = new ClassPathResource("demo/" + version + "/" + filename);
        try {
            return resource.getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new UncheckedIOException("Failed to read demo template: " + filename, ex);
        }
    }

    private static String normalizeVersion(String version) {
        if ("v1".equals(version) || "v2".equals(version)) {
            return version;
        }
        throw new BadRequestException(ErrorCode.VALIDATION_FAILED, "Version must be v1 or v2.");
    }
}
