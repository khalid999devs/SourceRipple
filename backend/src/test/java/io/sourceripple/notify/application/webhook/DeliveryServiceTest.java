package io.sourceripple.notify.application.webhook;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.sourceripple.notify.application.NotificationService;
import io.sourceripple.notify.application.webhook.DeliveryService.Kind;
import io.sourceripple.notify.domain.model.DeliveryState;
import io.sourceripple.notify.domain.model.WebhookDelivery;
import io.sourceripple.notify.domain.model.WebhookEndpoint;
import io.sourceripple.notify.domain.repository.WebhookDeliveryRepository;
import io.sourceripple.notify.domain.repository.WebhookEndpointRepository;
import io.sourceripple.notify.infrastructure.SecretCipher;
import io.sourceripple.shared.infrastructure.config.SourceRippleProperties;
import io.sourceripple.source.application.fetch.WebhookTransport;
import io.sourceripple.source.application.fetch.failure.SourceFetchFailedException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import tools.jackson.databind.json.JsonMapper;

class DeliveryServiceTest {

    private static final Instant NOW = Instant.parse("2026-11-20T09:00:00Z");
    private static final UUID ID = UUID.randomUUID();

    private final WebhookDeliveryRepository deliveries = mock(WebhookDeliveryRepository.class);
    private final WebhookTransport transport = mock(WebhookTransport.class);
    private DeliveryService service;
    private WebhookDelivery delivery;

    @BeforeEach
    void setUp() {
        var properties = new SourceRippleProperties(null, "dGVzdC1vbmx5LWtleS0zMi1ieXRlcy1sb25nLWtleSE=", null,
                null, null, null, null, null, null, new SourceRippleProperties.Webhooks(Duration.ofSeconds(5), 6),
                null, null);
        SecretCipher cipher = new SecretCipher(properties);
        service = new DeliveryService(deliveries, mock(WebhookEndpointRepository.class), transport,
                new WebhookSigner(), cipher, mock(NotificationService.class), JsonMapper.builder().build(),
                mock(PlatformTransactionManager.class), Clock.fixed(NOW, ZoneOffset.UTC), properties);
        WebhookEndpoint endpoint = new WebhookEndpoint(null, "https://hooks.example/sr",
                cipher.encrypt("receiver-secret-with-at-least-32-chars"), List.of("impact.detected"), NOW);
        delivery = new WebhookDelivery(endpoint, UUID.randomUUID(), "evt_1", "impact.detected",
                Map.of("eventId", "evt_1"), NOW.minusSeconds(1));
        when(deliveries.lockById(ID)).thenReturn(Optional.of(delivery));
        when(deliveries.findById(ID)).thenReturn(Optional.of(delivery));
    }

    @Test
    void okMeansDelivered() {
        respond(200);

        assertThat(service.attempt(ID)).isTrue();
        assertThat(delivery.getState()).isEqualTo(DeliveryState.DELIVERED);
        assertThat(delivery.getDeliveredAt()).isEqualTo(NOW);
    }

    @Test
    void notFoundFailsWithoutRetry() {
        respond(404);

        service.attempt(ID);
        assertThat(delivery.getState()).isEqualTo(DeliveryState.FAILED);
        assertThat(delivery.getLastResponseCode()).isEqualTo(404);
    }

    @Test
    void tooManyRequestsRetriesAfterOneMinute() {
        respond(429);

        service.attempt(ID);
        assertThat(delivery.getState()).isEqualTo(DeliveryState.RETRYING);
        assertThat(delivery.getNextAttemptAt()).isEqualTo(NOW.plus(Duration.ofMinutes(1)));
    }

    @Test
    void networkErrorRetriesLikeA5xx() {
        when(transport.post(any(), anyMap(), any(), any())).thenThrow(SourceFetchFailedException.retryable("down"));

        service.attempt(ID);
        assertThat(delivery.getState()).isEqualTo(DeliveryState.RETRYING);
        assertThat(delivery.getLastError()).isEqualTo("down");
    }

    @Test
    void backoffFollowsTheScheduleThenGivesUpAfterSixAttempts() {
        assertThat(DeliveryService.classify(503, 2, 6).retryIn()).isEqualTo(Duration.ofMinutes(5));
        assertThat(DeliveryService.classify(500, 3, 6).retryIn()).isEqualTo(Duration.ofMinutes(30));
        assertThat(DeliveryService.classify(408, 4, 6).retryIn()).isEqualTo(Duration.ofHours(2));
        assertThat(DeliveryService.classify(null, 5, 6).retryIn()).isEqualTo(Duration.ofHours(6));
        assertThat(DeliveryService.classify(503, 6, 6).kind()).isEqualTo(Kind.FAILED);
        assertThat(DeliveryService.classify(301, 1, 6).kind()).isEqualTo(Kind.FAILED);
        assertThat(DeliveryService.classify(204, 1, 6).kind()).isEqualTo(Kind.DELIVERED);
    }

    @Test
    void signedHeadersCarryTheStableEventId() {
        respond(200);

        service.attempt(ID);
        verify(transport).post(eq("https://hooks.example/sr"),
                argThat(headers -> "evt_1".equals(headers.get("X-SR-Event-Id"))
                        && String.valueOf(NOW.getEpochSecond()).equals(headers.get("X-SR-Timestamp"))
                        && headers.get("X-SR-Signature").startsWith("v1=")),
                any(), eq(Duration.ofSeconds(5)));
    }

    private void respond(int status) {
        when(transport.post(any(), anyMap(), any(), any())).thenReturn(status);
    }
}
