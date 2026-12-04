package io.sourceripple.notify.application.webhook;

import io.sourceripple.identity.application.access.AccessPolicy;
import io.sourceripple.notify.api.dto.CreateWebhookRequest;
import io.sourceripple.notify.api.dto.UpdateWebhookRequest;
import io.sourceripple.notify.api.dto.WebhookDeliveryResponse;
import io.sourceripple.notify.api.dto.WebhookResponse;
import io.sourceripple.notify.application.WebhookChannel;
import io.sourceripple.notify.domain.ImpactNotification;
import io.sourceripple.notify.domain.SourceChangeNotification;
import io.sourceripple.notify.domain.model.WebhookDelivery;
import io.sourceripple.notify.domain.model.WebhookEndpoint;
import io.sourceripple.notify.domain.repository.WebhookDeliveryRepository;
import io.sourceripple.notify.domain.repository.WebhookEndpointRepository;
import io.sourceripple.notify.infrastructure.SecretCipher;
import io.sourceripple.shared.api.ErrorCode;
import io.sourceripple.shared.api.PageResponse;
import io.sourceripple.shared.api.error.status.BadRequestException;
import io.sourceripple.shared.api.error.status.NotFoundException;
import io.sourceripple.shared.infrastructure.config.SourceRippleProperties;
import io.sourceripple.source.domain.CanonicalUrl;
import io.sourceripple.source.domain.UrlCanonicalizer;
import io.sourceripple.workspace.domain.Project;
import jakarta.persistence.EntityManager;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class WebhookEndpointService {

    public static final String PING = "ping";
    private static final Set<String> EVENT_TYPES = Set.of(ImpactNotification.EVENT_TYPE, SourceChangeNotification.EVENT_TYPE);

    private final WebhookEndpointRepository endpoints;
    private final WebhookDeliveryRepository deliveries;
    private final DeliveryService delivery;
    private final SecretCipher cipher;
    private final UrlCanonicalizer urls;
    private final AccessPolicy access;
    private final EntityManager entities;
    private final TransactionTemplate tx;
    private final Clock clock;
    private final boolean allowPlainHttp;
    private final SecureRandom random = new SecureRandom();

    public WebhookEndpointService(WebhookEndpointRepository endpoints, WebhookDeliveryRepository deliveries,
            DeliveryService delivery, SecretCipher cipher, UrlCanonicalizer urls, AccessPolicy access,
            EntityManager entities, PlatformTransactionManager transactions, Clock clock,
            SourceRippleProperties properties) {
        this.endpoints = endpoints;
        this.deliveries = deliveries;
        this.delivery = delivery;
        this.cipher = cipher;
        this.urls = urls;
        this.access = access;
        this.entities = entities;
        this.tx = new TransactionTemplate(transactions);
        this.clock = clock;
        this.allowPlainHttp = properties.fetch() != null && properties.fetch().allowPrivateTargets();
    }

    @PreAuthorize("hasRole('MAINTAINER')")
    @Transactional
    public WebhookResponse create(UUID projectId, CreateWebhookRequest request) {
        access.requireProjectMember(projectId);
        String secret = request.secret() == null ? newSecret() : request.secret();
        WebhookEndpoint endpoint = endpoints.save(new WebhookEndpoint(entities.getReference(Project.class, projectId),
                url(request.url()), cipher.encrypt(secret), eventTypes(request.eventTypes()), clock.instant()));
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
        return WebhookResponse.from(endpoints.findById(id).orElseThrow(WebhookEndpointService::notFound));
    }

    @PreAuthorize("hasRole('MAINTAINER')")
    @Transactional
    public WebhookResponse update(UUID id, UpdateWebhookRequest request) {
        access.requireWebhookMember(id);
        WebhookEndpoint endpoint = endpoints.findByIdForUpdate(id).orElseThrow(WebhookEndpointService::notFound);
        endpoint.update(request.url() == null ? null : url(request.url()),
                request.eventTypes() == null ? null : eventTypes(request.eventTypes()), request.enabled());
        return WebhookResponse.from(endpoint);
    }

    @PreAuthorize("hasRole('MAINTAINER')")
    @Transactional
    public void delete(UUID id) {
        access.requireWebhookMember(id);
        endpoints.delete(endpoints.findByIdForUpdate(id).orElseThrow(WebhookEndpointService::notFound));
    }

    @Transactional(readOnly = true)
    public PageResponse<WebhookDeliveryResponse> deliveries(UUID id, int page, int size) {
        access.requireWebhookMember(id);
        return PageResponse.from(
                deliveries.findByEndpointIdOrderByCreatedAtDesc(id, PageResponse.request(page, size, Sort.unsorted())),
                WebhookDeliveryResponse::from);
    }

    /** Sends a signed ping right away, so the caller sees the receiver's answer in the response. */
    @PreAuthorize("hasRole('MAINTAINER')")
    @Transactional(propagation = Propagation.NEVER)
    public WebhookDeliveryResponse ping(UUID id) {
        UUID deliveryId = tx.execute(status -> {
            access.requireWebhookMember(id);
            WebhookEndpoint endpoint = endpoints.findById(id).orElseThrow(WebhookEndpointService::notFound);
            Instant now = clock.instant();
            String eventId = WebhookChannel.newEventId();
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("eventId", eventId);
            payload.put("type", PING);
            payload.put("projectId", endpoint.getProject().getId().toString());
            payload.put("webhookId", id.toString());
            payload.put("occurredAt", now.toString());
            return deliveries.save(new WebhookDelivery(endpoint, null, eventId, PING, payload, now)).getId();
        });
        delivery.attempt(deliveryId);
        return tx.execute(status -> WebhookDeliveryResponse.from(deliveries.findById(deliveryId).orElseThrow()));
    }

    private String url(String raw) {
        CanonicalUrl url = urls.canonicalize(raw);
        if (!"https".equals(url.scheme()) && !allowPlainHttp) {
            throw new BadRequestException(ErrorCode.VALIDATION_FAILED, "Webhook URLs must use https.");
        }
        return url.value();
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
