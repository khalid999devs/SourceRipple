package io.sourceripple.diff.domain.model;

import io.sourceripple.source.domain.model.Source;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.UuidGenerator;

@Entity
@Table(name = "source_versions")
public class SourceVersion {

    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "source_id", nullable = false)
    private Source source;

    @Column(name = "fetched_at", nullable = false)
    private Instant fetchedAt;

    @Column(columnDefinition = "text")
    private String title;

    @Column(name = "content_sha256", nullable = false, length = 64)
    private String contentSha256;

    @Column(name = "normalized_text", nullable = false, columnDefinition = "text")
    private String normalizedText;

    @Column(name = "byte_count", nullable = false)
    private long byteCount;

    @Column(name = "http_status", nullable = false)
    private int httpStatus;

    protected SourceVersion() {}

    public SourceVersion(
            Source source,
            Instant fetchedAt,
            String title,
            String contentSha256,
            String normalizedText,
            long byteCount,
            int httpStatus) {
        this.source = source;
        this.fetchedAt = fetchedAt;
        this.title = title;
        this.contentSha256 = contentSha256;
        this.normalizedText = normalizedText;
        this.byteCount = byteCount;
        this.httpStatus = httpStatus;
    }

    public UUID getId() {
        return id;
    }

    public Source getSource() {
        return source;
    }

    public Instant getFetchedAt() {
        return fetchedAt;
    }

    public String getTitle() {
        return title;
    }

    public String getContentSha256() {
        return contentSha256;
    }

    public String getNormalizedText() {
        return normalizedText;
    }

    public long getByteCount() {
        return byteCount;
    }

    public int getHttpStatus() {
        return httpStatus;
    }
}
