package io.sourceripple.notify.application.webhook;

import static io.sourceripple.notify.domain.model.DeliveryState.DELIVERING;
import static io.sourceripple.notify.domain.model.DeliveryState.QUEUED;
import static io.sourceripple.notify.domain.model.DeliveryState.RETRYING;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import io.sourceripple.notify.application.NotificationService;
import io.sourceripple.notify.domain.model.DeliveryState;
import io.sourceripple.notify.domain.model.NotificationKind;
import io.sourceripple.notify.domain.model.WebhookDelivery;
import io.sourceripple.notify.domain.model.WebhookEndpoint;
import io.sourceripple.notify.domain.repository.WebhookDeliveryRepository;
import io.sourceripple.notify.domain.repository.WebhookEndpointRepository;
import io.sourceripple.notify.infrastructure.SecretCipher;
import io.sourceripple.shared.infrastructure.SourceRippleMetrics;
import io.sourceripple.shared.infrastructure.config.SourceRippleProperties;
import io.sourceripple.source.application.fetch.WebhookTransport;
import io.sourceripple.source.application.fetch.failure.SourceFetchBlockedException;
import io.sourceripple.workspace.domain.Project;
import java.net.URI;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

/**
 * Sends outbox rows. Each attempt claims its row in one short transaction, posts with no transaction open,
 * then records the answer in a second one, so a slow receiver never holds a database lock.
 */
@Service
@Transactional(propagation = Propagation.NEVER)
public class DeliveryService {

    static final List<Duration> BACKOFF = List.of(Duration.ofMinutes(1), Duration.ofMinutes(5),
            Duration.ofMinutes(30), Duration.ofHours(2), Duration.ofHours(6));
    private static final Duration LEASE = Duration.ofMinutes(1);
    private static final Set<DeliveryState> DUE = EnumSet.of(QUEUED, RETRYING, DELIVERING);
    private static final int BATCH = 50;
    private static final Logger log = LoggerFactory.getLogger(DeliveryService.class);

    private final WebhookDeliveryRepository deliveries;
    private final WebhookEndpointRepository endpoints;
    private final WebhookTransport transport;
    private final WebhookSigner signer;
    private final SecretCipher cipher;
    private final NotificationService notifications;
    private final JsonMapper json;
    private final TransactionTemplate tx;
    private final Clock clock;
    private final Duration timeout;
    private final int maxAttempts;
    private final SourceRippleMetrics metrics;

    public DeliveryService(WebhookDeliveryRepository deliveries, WebhookEndpointRepository endpoints,
            WebhookTransport transport, WebhookSigner signer, SecretCipher cipher, NotificationService notifications,
            JsonMapper json, PlatformTransactionManager transactions, Clock clock, SourceRippleProperties properties) {
        this(deliveries, endpoints, transport, signer, cipher, notifications, json, transactions, clock, properties,
                new SourceRippleMetrics(new SimpleMeterRegistry()));
    }

    @Autowired
    public DeliveryService(WebhookDeliveryRepository deliveries, WebhookEndpointRepository endpoints,
            WebhookTransport transport, WebhookSigner signer, SecretCipher cipher, NotificationService notifications,
            JsonMapper json, PlatformTransactionManager transactions, Clock clock, SourceRippleProperties properties,
            SourceRippleMetrics metrics) {
        this.deliveries = deliveries;
        this.endpoints = endpoints;
        this.transport = transport;
        this.signer = signer;
        this.cipher = cipher;
        this.notifications = notifications;
        this.json = json;
        this.tx = new TransactionTemplate(transactions);
        this.clock = clock;
        var webhooks = properties.webhooks();
        this.timeout = webhooks == null || webhooks.timeout() == null ? Duration.ofSeconds(5) : webhooks.timeout();
        this.maxAttempts = webhooks == null || webhooks.maxAttempts() < 1 ? BACKOFF.size() + 1 : webhooks.maxAttempts();
        this.metrics = metrics;
    }

    /** First attempt for the rows a change event just committed. Returns how many were attempted. */
    public int dispatchQueued(UUID changeEventId) {
        int attempted = 0;
        for (UUID id : tx.execute(status -> deliveries.findQueuedIds(changeEventId))) {
            attempted += attempt(id) ? 1 : 0;
        }
        return attempted;
    }

    /** Retries and leftovers that are due, until the deadline from {@link System#nanoTime()} passes. */
    public int dispatchDue(long deadlineNanos) {
        int attempted = 0;
        List<UUID> due = tx.execute(status -> deliveries.findDueIds(DUE, clock.instant(), PageRequest.of(0, BATCH)));
        for (UUID id : due) {
            if (deadlineNanos - System.nanoTime() <= 0) {
                break;
            }
            attempted += attempt(id) ? 1 : 0;
        }
        return attempted;
    }

    public boolean attempt(UUID deliveryId) {
        Request request = tx.execute(status -> claim(deliveryId));
        if (request == null) {
            return false;
        }
        long start = System.nanoTime();
        Answer answer;
        try {
            answer = send(request);
        } finally {
            metrics.webhookDeliveryDuration().record(System.nanoTime() - start, TimeUnit.NANOSECONDS);
        }
        tx.executeWithoutResult(status -> record(deliveryId, answer));
        return true;
    }

    private Request claim(UUID deliveryId) {
        WebhookDelivery delivery = deliveries.lockById(deliveryId).orElse(null);
        Instant now = clock.instant();
        if (delivery == null || !DUE.contains(delivery.getState())
                || (delivery.getNextAttemptAt() != null && delivery.getNextAttemptAt().isAfter(now))) {
            return null;
        }
        WebhookEndpoint endpoint = delivery.getEndpoint();
        if (delivery.getAttemptCount() >= maxAttempts) {
            delivery.failed(delivery.getLastResponseCode(), "The last attempt did not finish.");
            countEndpoint(delivery, false);
            metrics.recordWebhookDelivery("FAILED");
            return null;
        }
        if (!endpoint.isEnabled() && delivery.getChangeEventId() != null) {
            delivery.failed(null, "The endpoint is disabled.");
            return null;
        }
        delivery.startAttempt(now.plus(LEASE));
        byte[] body = json.writeValueAsBytes(delivery.getPayload());
        String timestamp = Long.toString(now.getEpochSecond());
        String signature = signer.sign(cipher.decrypt(endpoint.getEncryptedSecret()), timestamp, body);
        return new Request(endpoint.getUrl(), Map.of(
                "X-SR-Event-Id", delivery.getEventId(),
                "X-SR-Event-Type", delivery.getEventType(),
                "X-SR-Timestamp", timestamp,
                "X-SR-Signature", signature), body);
    }

    private Answer send(Request request) {
        try {
            return new Answer(transport.post(request.url(), request.headers(), request.body(), timeout), null, false);
        } catch (SourceFetchBlockedException blocked) {
            return new Answer(null, blocked.getMessage(), true);
        } catch (RuntimeException failure) {
            log.info("Webhook attempt failed ({})", failure.getClass().getSimpleName());
            return new Answer(null, failure.getMessage(), false);
        }
    }

    private void record(UUID deliveryId, Answer answer) {
        WebhookDelivery delivery = deliveries.findById(deliveryId).orElse(null);
        if (delivery == null) {
            return;
        }
        Integer status = answer.status();
        String error = answer.error() != null ? answer.error() : status != null && !isSuccess(status) ? "HTTP " + status : null;
        Decision decision = answer.blocked() ? Decision.fail() : classify(status, delivery.getAttemptCount(), maxAttempts);
        switch (decision.kind()) {
            case DELIVERED -> {
                delivery.delivered(status, clock.instant());
                countEndpoint(delivery, true);
                metrics.recordWebhookDelivery("DELIVERED");
            }
            case RETRY -> {
                delivery.retryAt(status, error, clock.instant().plus(decision.retryIn()));
                metrics.recordWebhookDelivery("RETRYING");
            }
            case FAILED -> {
                delivery.failed(status, error);
                countEndpoint(delivery, false);
                metrics.recordWebhookDelivery("FAILED");
            }
        }
    }

    /** A test ping never moves the endpoint's failure count. */
    private void countEndpoint(WebhookDelivery delivery, boolean delivered) {
        if (delivery.getChangeEventId() == null) {
            return;
        }
        WebhookEndpoint endpoint = endpoints.findByIdForUpdate(delivery.getEndpoint().getId()).orElse(null);
        if (endpoint == null) {
            return;
        }
        if (delivered) {
            endpoint.recordDelivered();
        } else if (endpoint.recordFailedEvent()) {
            Project project = endpoint.getProject();
            notifications.notifyMembers(project.getOrganization().getId(), project.getId(),
                    NotificationKind.WEBHOOK_FAILING, "Webhook to " + host(endpoint.getUrl()) + " was turned off after "
                            + WebhookEndpoint.FAILURES_BEFORE_DISABLE + " failed events in " + project.getName());
        }
    }

    static Decision classify(Integer status, int attempt, int maxAttempts) {
        if (status != null && isSuccess(status)) {
            return Decision.delivered();
        }
        boolean retryable = status == null || status == 408 || status == 429 || status >= 500;
        if (!retryable || attempt >= maxAttempts) {
            return Decision.fail();
        }
        return new Decision(Kind.RETRY, BACKOFF.get(Math.min(Math.max(attempt, 1), BACKOFF.size()) - 1));
    }

    private static boolean isSuccess(int status) {
        return status >= 200 && status < 300;
    }

    private static String host(String url) {
        String host = URI.create(url).getHost();
        return host == null ? "the endpoint" : host;
    }

    enum Kind { DELIVERED, RETRY, FAILED }

    record Decision(Kind kind, Duration retryIn) {
        static Decision delivered() {
            return new Decision(Kind.DELIVERED, null);
        }

        static Decision fail() {
            return new Decision(Kind.FAILED, null);
        }
    }

    private record Request(String url, Map<String, String> headers, byte[] body) {}

    private record Answer(Integer status, String error, boolean blocked) {}
}
