package io.sourceripple.diff.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.UUID;
import org.hibernate.annotations.UuidGenerator;

@Entity
@Table(name = "source_sections")
public class SourceSection {

    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "version_id", nullable = false)
    private SourceVersion version;

    @Column(nullable = false)
    private int position;

    @Column(name = "stable_key", nullable = false, length = 500)
    private String stableKey;

    @Column(nullable = false, columnDefinition = "text")
    private String title;

    @Column(name = "body_text", nullable = false, columnDefinition = "text")
    private String bodyText;

    @Column(name = "section_sha256", nullable = false, length = 64)
    private String sectionSha256;

    protected SourceSection() {}

    public SourceSection(
            SourceVersion version,
            int position,
            String stableKey,
            String title,
            String bodyText,
            String sectionSha256) {
        this.version = version;
        this.position = position;
        this.stableKey = stableKey;
        this.title = title;
        this.bodyText = bodyText;
        this.sectionSha256 = sectionSha256;
    }

    public UUID getId() {
        return id;
    }

    public SourceVersion getVersion() {
        return version;
    }

    public int getPosition() {
        return position;
    }

    public String getStableKey() {
        return stableKey;
    }

    public String getTitle() {
        return title;
    }

    public String getBodyText() {
        return bodyText;
    }

    public String getSectionSha256() {
        return sectionSha256;
    }
}
