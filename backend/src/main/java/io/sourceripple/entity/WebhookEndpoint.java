package io.sourceripple.entity;

import io.sourceripple.entity.enums.WebhookKind;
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
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UuidGenerator;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "webhook_endpoints")
public class WebhookEndpoint {

    public static final int FAILURES_BEFORE_DISABLE = 10;

    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @Column(nullable = false, length = 2048)
    private String url;

    @Column(name = "encrypted_secret", nullable = false, length = 200)
    private String encryptedSecret;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "event_types", nullable = false, columnDefinition = "jsonb")
    private List<String> eventTypes = List.of();

    @Column(nullable = false)
    private boolean enabled = true;

    @Column(name = "consecutive_failures", nullable = false)
    private int consecutiveFailures;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private WebhookKind kind = WebhookKind.WEBHOOK;

    // Slack and Discord only. The url column then holds a shortened form that is safe to show.
    @Column(name = "encrypted_url", columnDefinition = "text")
    private String encryptedUrl;

    protected WebhookEndpoint() {}

    public WebhookEndpoint(Project project, String url, String encryptedSecret, List<String> eventTypes,
            Instant createdAt) {
        this.project = project;
        this.url = url;
        this.encryptedSecret = encryptedSecret;
        this.eventTypes = List.copyOf(eventTypes);
        this.createdAt = createdAt;
    }

    public WebhookEndpoint(Project project, WebhookKind kind, String displayUrl, String encryptedUrl,
            String encryptedSecret, List<String> eventTypes, Instant createdAt) {
        this(project, displayUrl, encryptedSecret, eventTypes, createdAt);
        this.kind = kind;
        this.encryptedUrl = encryptedUrl;
    }

    public boolean subscribesTo(String eventType) {
        return enabled && eventTypes.contains(eventType);
    }

    public void update(String url, List<String> eventTypes, Boolean enabled) {
        if (url != null) {
            this.url = url;
        }
        if (eventTypes != null) {
            this.eventTypes = List.copyOf(eventTypes);
        }
        if (enabled != null) {
            this.enabled = enabled;
            if (enabled) {
                consecutiveFailures = 0;
            }
        }
    }

    public void changeChatUrl(String displayUrl, String encryptedUrl) {
        this.url = displayUrl;
        this.encryptedUrl = encryptedUrl;
    }

    public void recordDelivered() {
        consecutiveFailures = 0;
    }

    /** Returns true when this failure disabled the endpoint. */
    public boolean recordFailedEvent() {
        consecutiveFailures++;
        if (enabled && consecutiveFailures >= FAILURES_BEFORE_DISABLE) {
            enabled = false;
            return true;
        }

        return false;
    }

    public UUID getId() {
        return id;
    }

    public Project getProject() {
        return project;
    }

    public String getUrl() {
        return url;
    }

    public String getEncryptedSecret() {
        return encryptedSecret;
    }

    public List<String> getEventTypes() {
        return eventTypes;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public int getConsecutiveFailures() {
        return consecutiveFailures;
    }

    public WebhookKind getKind() {
        return kind;
    }

    public String getEncryptedUrl() {
        return encryptedUrl;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
