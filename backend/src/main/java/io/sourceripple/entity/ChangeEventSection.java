package io.sourceripple.entity;

import io.sourceripple.entity.enums.ChangeType;
import io.sourceripple.entity.enums.MatchState;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UuidGenerator;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "change_event_sections")
public class ChangeEventSection {

    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "change_event_id", nullable = false)
    private ChangeEvent changeEvent;

    @Column(name = "section_key", nullable = false, length = 500)
    private String sectionKey;

    @Column(nullable = false, columnDefinition = "text")
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(name = "change_type", nullable = false, length = 20)
    private ChangeType changeType;

    @Enumerated(EnumType.STRING)
    @Column(name = "match_state", nullable = false, length = 20)
    private MatchState matchState;

    @Column(name = "old_text", columnDefinition = "text")
    private String oldText;

    @Column(name = "new_text", columnDefinition = "text")
    private String newText;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "diff_ops", nullable = false, columnDefinition = "jsonb")
    private List<DiffOp> diffOps;

    protected ChangeEventSection() {}

    public ChangeEventSection(
            ChangeEvent changeEvent,
            String sectionKey,
            String title,
            ChangeType changeType,
            MatchState matchState,
            String oldText,
            String newText,
            List<DiffOp> diffOps) {
        this.changeEvent = changeEvent;
        this.sectionKey = sectionKey;
        this.title = title;
        this.changeType = changeType;
        this.matchState = matchState;
        this.oldText = oldText;
        this.newText = newText;
        this.diffOps = List.copyOf(diffOps);
    }

    public UUID getId() {
        return id;
    }

    public ChangeEvent getChangeEvent() {
        return changeEvent;
    }

    public String getSectionKey() {
        return sectionKey;
    }

    public String getTitle() {
        return title;
    }

    public ChangeType getChangeType() {
        return changeType;
    }

    public MatchState getMatchState() {
        return matchState;
    }

    public String getOldText() {
        return oldText;
    }

    public String getNewText() {
        return newText;
    }

    public List<DiffOp> getDiffOps() {
        return List.copyOf(diffOps);
    }

    public record DiffOp(Operation op, String text) {}

    public enum Operation {
        EQUAL,
        INSERT,
        DELETE
    }
}
