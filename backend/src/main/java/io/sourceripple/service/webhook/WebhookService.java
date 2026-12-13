package io.sourceripple.service.webhook;

import io.sourceripple.config.SourceRippleProperties;
import io.sourceripple.dto.PageResponse;
import io.sourceripple.dto.webhook.CreateWebhookRequest;
import io.sourceripple.dto.webhook.UpdateWebhookRequest;
import io.sourceripple.dto.webhook.WebhookDeliveryResponse;
import io.sourceripple.dto.webhook.WebhookResponse;
import io.sourceripple.entity.Project;
import io.sourceripple.entity.WebhookEndpoint;
import io.sourceripple.entity.enums.WebhookKind;
import io.sourceripple.exception.BadRequestException;
import io.sourceripple.exception.ErrorCode;
import io.sourceripple.exception.NotFoundException;
import io.sourceripple.repository.WebhookDeliveryRepository;
import io.sourceripple.repository.WebhookEndpointRepository;
import io.sourceripple.security.AccessPolicy;
import io.sourceripple.service.fetch.CanonicalUrl;
import io.sourceripple.service.fetch.UrlCanonicalizer;
import io.sourceripple.service.notification.ImpactNotification;
import io.sourceripple.service.notification.SourceChangeNotification;
import jakarta.persistence.EntityManager;
import java.security.SecureRandom;
import java.time.Clock;
import java.util.Base64;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WebhookService {

    private static final Set<String> EVENT_TYPES = Set.of(ImpactNotification.EVENT_TYPE, SourceChangeNotification.EVENT_TYPE);

    private final WebhookEndpointRepository endpoints;
    private final WebhookDeliveryRepository deliveries;
    private final SecretCipher cipher;
    private final UrlCanonicalizer urls;
    private final AccessPolicy access;
    private final EntityManager entities;
    private final Clock clock;
    private final boolean allowPlainHttp;
    private final SecureRandom random = new SecureRandom();

    public WebhookService(WebhookEndpointRepository endpoints, WebhookDeliveryRepository deliveries,
            SecretCipher cipher, UrlCanonicalizer urls, AccessPolicy access, EntityManager entities, Clock clock,
            SourceRippleProperties properties) {
        this.endpoints = endpoints;
        this.deliveries = deliveries;
        this.cipher = cipher;
        this.urls = urls;
        this.access = access;
        this.entities = entities;
        this.clock = clock;
        this.allowPlainHttp = properties.fetch() != null && properties.fetch().allowPrivateTargets();
    }

    @PreAuthorize("hasRole('MAINTAINER')")
    @Transactional
    public WebhookResponse create(UUID projectId, CreateWebhookRequest request) {
        access.requireProjectMember(projectId);
        WebhookKind kind = request.kind() == null ? WebhookKind.WEBHOOK : request.kind();
        Project project = entities.getReference(Project.class, projectId);

        if (kind.isChat()) {
            if (request.secret() != null) {
                throw new BadRequestException(ErrorCode.VALIDATION_FAILED,
                        "Slack and Discord messages are not signed, so leave the secret out.");
            }

            String url = chatUrl(kind, request.url());
            // The secret column is required, but nothing is signed for a chat, so it holds an unused random value.
            WebhookEndpoint endpoint = endpoints.save(new WebhookEndpoint(project, kind, shortened(url),
                    cipher.encrypt(url), cipher.encrypt(newSecret()), eventTypes(request.eventTypes()),
                    clock.instant()));
            return WebhookResponse.from(endpoint);
        }

        String secret = request.secret() == null ? newSecret() : request.secret();
        WebhookEndpoint endpoint = endpoints.save(new WebhookEndpoint(project, url(request.url()),
                cipher.encrypt(secret), eventTypes(request.eventTypes()), clock.instant()));
        return WebhookResponse.from(endpoint, secret);
    }

    @Transactional(readOnly = true)
    public List<WebhookResponse> list(UUID projectId) {
        access.requireProjectMember(projectId);
        return endpoints.findByProjectIdOrderByCreatedAtAsc(projectId).stream().map(WebhookResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public WebhookResponse get(UUID id) {
        access.requireWebhookMember(id);
        return WebhookResponse.from(endpoints.findById(id).orElseThrow(WebhookService::notFound));
    }

    @PreAuthorize("hasRole('MAINTAINER')")
    @Transactional
    public WebhookResponse update(UUID id, UpdateWebhookRequest request) {
        access.requireWebhookMember(id);
        WebhookEndpoint endpoint = endpoints.findByIdForUpdate(id).orElseThrow(WebhookService::notFound);
        boolean chat = endpoint.getKind().isChat();

        if (chat && request.url() != null) {
            String url = chatUrl(endpoint.getKind(), request.url());
            endpoint.changeChatUrl(shortened(url), cipher.encrypt(url));
        }

        endpoint.update(request.url() == null || chat ? null : url(request.url()),
                request.eventTypes() == null ? null : eventTypes(request.eventTypes()), request.enabled());
        return WebhookResponse.from(endpoint);
    }

    @PreAuthorize("hasRole('MAINTAINER')")
    @Transactional
    public void delete(UUID id) {
        access.requireWebhookMember(id);
        endpoints.delete(endpoints.findByIdForUpdate(id).orElseThrow(WebhookService::notFound));
    }

    @Transactional(readOnly = true)
    public PageResponse<WebhookDeliveryResponse> deliveries(UUID id, int page, int size) {
        access.requireWebhookMember(id);
        return PageResponse.from(
                deliveries.findByEndpointIdOrderByCreatedAtDesc(id, PageResponse.request(page, size, Sort.unsorted())),
                WebhookDeliveryResponse::from);
    }

    private String url(String raw) {
        CanonicalUrl url = urls.canonicalize(raw);
        if (!"https".equals(url.scheme()) && !allowPlainHttp) {
            throw new BadRequestException(ErrorCode.VALIDATION_FAILED, "Webhook URLs must use https.");
        }

        return url.value();
    }

    // Only the official incoming webhook addresses are accepted, so a chat endpoint cannot be pointed elsewhere.
    private String chatUrl(WebhookKind kind, String raw) {
        CanonicalUrl url = urls.canonicalize(raw);
        String path = url.value().substring(url.origin().length());
        boolean valid = "https".equals(url.scheme()) && url.port() == 443 && switch (kind) {
            case SLACK -> url.host().equals("hooks.slack.com") && path.startsWith("/services/");
            case DISCORD -> (url.host().equals("discord.com") || url.host().equals("discordapp.com"))
                    && path.startsWith("/api/webhooks/");
            case WEBHOOK -> false;
        };

        if (!valid) {
            throw new BadRequestException(ErrorCode.VALIDATION_FAILED, kind == WebhookKind.SLACK
                    ? "Use a Slack incoming webhook URL that starts with https://hooks.slack.com/services/."
                    : "Use a Discord webhook URL that starts with https://discord.com/api/webhooks/.");
        }

        return url.value();
    }

    // Keeps the host and the last four characters, which is enough to tell two channels apart.
    static String shortened(String url) {
        int pathStart = url.indexOf('/', url.indexOf("://") + 3);
        String origin = pathStart < 0 ? url : url.substring(0, pathStart);
        String tail = url.length() > 4 ? url.substring(url.length() - 4) : url;
        return origin + "/..." + tail;
    }

    private static List<String> eventTypes(List<String> requested) {
        Set<String> types = new LinkedHashSet<>();

        for (String type : requested) {
            String trimmed = type == null ? "" : type.strip();
            if (!EVENT_TYPES.contains(trimmed)) {
                throw new BadRequestException(ErrorCode.VALIDATION_FAILED,
                        "Event types must be impact.detected or source.changed.");
            }

            types.add(trimmed);
        }
        if (types.isEmpty()) {
            throw new BadRequestException(ErrorCode.VALIDATION_FAILED, "Choose at least one event type.");
        }

        return List.copyOf(types);
    }

    private String newSecret() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static NotFoundException notFound() {
        return new NotFoundException("The webhook was not found.");
    }
}
