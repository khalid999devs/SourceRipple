package io.sourceripple.diff.domain;

import static org.assertj.core.api.Assertions.assertThat;

import io.sourceripple.diff.domain.model.ChangeEventSection.Operation;
import io.sourceripple.diff.domain.repository.ChangeEventSectionRepository;
import io.sourceripple.support.AbstractIntegrationTest;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

class ChangeSchemaIT extends AbstractIntegrationTest {

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private ChangeEventSectionRepository sections;

    @Test
    void versionPruningClearsReferencesAndPreservesEvidence() throws Exception {
        UUID org = UUID.fromString(createOrganization(registerAndLogin("MAINTAINER"), "Change evidence"));
        UUID source = UUID.randomUUID();
        jdbc.update("""
                insert into sources (id, organization_id, canonical_url, kind, status)
                values (?, ?, 'https://vendor.example/docs', 'HTML', 'ACTIVE')
                """, source, org);

        UUID previous = UUID.randomUUID();
        UUID current = UUID.randomUUID();
        jdbc.update("""
                insert into source_versions (id, source_id, fetched_at, content_sha256, normalized_text, byte_count, http_status)
                values (?, ?, now() - interval '1 hour', repeat('a', 64), 'Old', 3, 200),
                       (?, ?, now(), repeat('b', 64), 'New', 3, 200)
                """, previous, source, current, source);

        UUID event = UUID.randomUUID();
        UUID section = UUID.randomUUID();
        jdbc.update("""
                insert into change_events (id, source_id, from_version_id, to_version_id, fingerprint, sections_changed, occurred_at)
                values (?, ?, ?, ?, repeat('c', 64), 1, now())
                """, event, source, previous, current);
        jdbc.update("""
                insert into change_event_sections (id, change_event_id, section_key, title, change_type, match_state,
                                                   old_text, new_text, diff_ops)
                values (?, ?, 'body', 'Body', 'MODIFIED', 'MATCHED', 'Old', 'New',
                        '[{"op":"DELETE","text":"Old"},{"op":"INSERT","text":"New"}]'::jsonb)
                """, section, event);

        jdbc.update("delete from source_versions where id = ?", previous);

        assertThat(jdbc.queryForObject("select from_version_id from change_events where id = ?", UUID.class, event))
                .isNull();
        assertThat(jdbc.queryForObject("select to_version_id from change_events where id = ?", UUID.class, event))
                .isEqualTo(current);
        var evidence = sections.findById(section).orElseThrow();
        assertThat(evidence.getOldText()).isEqualTo("Old");
        assertThat(evidence.getNewText()).isEqualTo("New");
        assertThat(evidence.getDiffOps()).extracting(operation -> operation.op())
                .containsExactly(Operation.DELETE, Operation.INSERT);
    }
}
