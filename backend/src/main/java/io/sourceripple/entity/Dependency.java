package io.sourceripple.entity;

import io.sourceripple.entity.enums.ObjectType;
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
import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UuidGenerator;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "dependencies")
public class Dependency {

    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "watch_id", nullable = false)
    private Watch watch;

    @Column(name = "section_key", length = 500)
    private String sectionKey;

    @Enumerated(EnumType.STRING)
    @Column(name = "object_type", nullable = false, length = 30)
    private ObjectType objectType;

    @Column(name = "external_id", nullable = false, length = 160)
    private String externalId;

    @Column(name = "display_name", nullable = false, length = 200)
    private String displayName;

    @Column(length = 2000)
    private String description;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private Map<String, Object> metadata;

    @Column(nullable = false)
    private boolean active;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Dependency() {}

    public Dependency(
            Watch watch,
            String sectionKey,
            ObjectType objectType,
            String externalId,
            String displayName,
            String description,
            Map<String, Object> metadata,
            boolean active,
            Instant createdAt) {
        this.watch = watch;
        update(sectionKey, objectType, externalId, displayName, description, metadata, active);
        this.createdAt = createdAt;
    }

    public void update(String sectionKey, ObjectType objectType, String externalId, String displayName,
            String description, Map<String, Object> metadata, boolean active) {
        this.sectionKey = sectionKey;
        this.objectType = objectType;
        this.externalId = externalId;
        this.displayName = displayName;
        this.description = description;
        this.metadata = metadata == null ? null : new LinkedHashMap<>(metadata);
        this.active = active;
    }

    // Moves the dependency to the new key of a section whose heading or anchor was renamed.
    public void followSection(String newKey) {
        this.sectionKey = newKey;
    }

    public UUID getId() {
        return id;
    }

    public Watch getWatch() {
        return watch;
    }

    public String getSectionKey() {
        return sectionKey;
    }

    public ObjectType getObjectType() {
        return objectType;
    }

    public String getExternalId() {
        return externalId;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }

    public Map<String, Object> getMetadata() {
        return metadata == null ? null : Collections.unmodifiableMap(metadata);
    }

    public boolean isActive() {
        return active;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
