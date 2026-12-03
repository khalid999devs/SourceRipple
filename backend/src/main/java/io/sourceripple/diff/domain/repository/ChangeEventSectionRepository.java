package io.sourceripple.diff.domain.repository;

import io.sourceripple.diff.domain.model.ChangeEventSection;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ChangeEventSectionRepository extends JpaRepository<ChangeEventSection, UUID> {

    List<ChangeEventSection> findByChangeEventIdOrderBySectionKeyAsc(UUID changeId);

    @Query(value = """
            select s.change_event_id as changeId, s.section_key as sectionKey, s.title as title,
                   left(coalesce((select op->>'text' from jsonb_array_elements(s.diff_ops) op
                                  where op->>'op' = 'DELETE' limit 1), s.old_text), 240) as oldText,
                   left(coalesce((select op->>'text' from jsonb_array_elements(s.diff_ops) op
                                  where op->>'op' = 'INSERT' limit 1), s.new_text), 240) as newText
            from change_event_sections s where s.change_event_id in (:changeIds)
            order by s.change_event_id, s.section_key
            """, nativeQuery = true)
    List<EvidenceRow> excerpts(Collection<UUID> changeIds);

    interface EvidenceRow {
        UUID getChangeId();
        String getSectionKey();
        String getTitle();
        String getOldText();
        String getNewText();
    }
}
