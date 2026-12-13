package io.sourceripple.unit.webhook;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import io.sourceripple.config.SourceRippleProperties;
import io.sourceripple.dto.webhook.CreateWebhookRequest;
import io.sourceripple.dto.webhook.WebhookResponse;
import io.sourceripple.entity.Project;
import io.sourceripple.entity.WebhookDelivery;
import io.sourceripple.entity.WebhookEndpoint;
import io.sourceripple.entity.enums.DeliveryState;
import io.sourceripple.entity.enums.WebhookKind;
import io.sourceripple.exception.BadRequestException;
import io.sourceripple.repository.WebhookDeliveryRepository;
import io.sourceripple.repository.WebhookEndpointRepository;
import io.sourceripple.security.AccessPolicy;
import io.sourceripple.service.SourceRippleMetrics;
import io.sourceripple.service.fetch.AddressPolicy;
import io.sourceripple.service.fetch.UrlCanonicalizer;
import io.sourceripple.service.fetch.WebhookTransport;
import io.sourceripple.service.notification.ImpactNotification;
import io.sourceripple.service.notification.NotificationService;
import io.sourceripple.service.webhook.SecretCipher;
import io.sourceripple.service.webhook.WebhookDeliveryService;
import io.sourceripple.service.webhook.WebhookService;
import io.sourceripple.service.webhook.WebhookSigner;
import jakarta.persistence.EntityManager;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.transaction.PlatformTransactionManager;
import tools.jackson.databind.json.JsonMapper;

// The addresses below only look like Slack and Discord webhooks. They hold no real workspace or token.
class ChatWebhookTest {

    private static final String SLACK_URL = "https://hooks.slack.com/services/example/channel/abcd";
    private static final String DISCORD_URL = "https://discordapp.com/api/webhooks/example/wxyz";
    private static final Instant NOW = Instant.parse("2026-12-13T09:00:00Z");

    private final SourceRippleProperties properties = mock(SourceRippleProperties.class);
    private final SecretCipher cipher;
    private final WebhookEndpointRepository endpoints = mock(WebhookEndpointRepository.class);
    private final WebhookDeliveryRepository deliveries = mock(WebhookDeliveryRepository.class);
    private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);

    ChatWebhookTest() {
        byte[] key = new byte[32];
        new SecureRandom().nextBytes(key);
        when(properties.encryptionKey()).thenReturn(Base64.getEncoder().encodeToString(key));
        cipher = new SecretCipher(properties);
        when(endpoints.save(any())).thenAnswer(call -> call.getArgument(0));
    }

    @Test
    void aSlackUrlIsStoredEncryptedAndShownShortened() {
        WebhookResponse created = service().create(UUID.randomUUID(), request(WebhookKind.SLACK, SLACK_URL, null));

        assertThat(created.kind()).isEqualTo(WebhookKind.SLACK);
        assertThat(created.url()).isEqualTo("https://hooks.slack.com/...abcd");
        assertThat(created.secret()).isNull();

        ArgumentCaptor<WebhookEndpoint> saved = ArgumentCaptor.forClass(WebhookEndpoint.class);
        verify(endpoints).save(saved.capture());
        assertThat(saved.getValue().getEncryptedUrl()).doesNotContain("hooks.slack.com");
        assertThat(cipher.decrypt(saved.getValue().getEncryptedUrl())).isEqualTo(SLACK_URL);
    }

    @Test
    void onlyTheOfficialIncomingWebhookAddressesAreAccepted() {
        WebhookService service = service();
        UUID project = UUID.randomUUID();

        assertThat(service.create(project, request(WebhookKind.DISCORD, DISCORD_URL, null)).url())
                .isEqualTo("https://discordapp.com/...wxyz");
        assertThatThrownBy(() -> service.create(project,
                request(WebhookKind.SLACK, "https://hooks.example/services/example", null)))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("hooks.slack.com");
        assertThatThrownBy(() -> service.create(project,
                request(WebhookKind.DISCORD, "https://discord.com/channels/example", null)))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("discord.com/api/webhooks");
        assertThatThrownBy(() -> service.create(project,
                request(WebhookKind.SLACK, SLACK_URL, "x".repeat(32))))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("not signed");
    }

    @Test
    void aChatMessageGoesUnsignedToTheStoredAddressAndA404FailsIt() {
        WebhookTransport transport = mock(WebhookTransport.class);
        when(transport.post(anyString(), anyMap(), any(), any())).thenReturn(404);
        WebhookDelivery delivery = chatDelivery();

        assertThat(deliveryService(transport).attempt(UUID.randomUUID())).isTrue();

        verify(transport).post(eq(SLACK_URL), eq(Map.of()), any(), any());
        assertThat(delivery.getState()).isEqualTo(DeliveryState.FAILED);
        assertThat(delivery.getLastResponseCode()).isEqualTo(404);
    }

    @Test
    void aRateLimitedChatMessageIsTriedAgainLater() {
        WebhookTransport transport = mock(WebhookTransport.class);
        when(transport.post(anyString(), anyMap(), any(), any())).thenReturn(429);
        WebhookDelivery delivery = chatDelivery();

        deliveryService(transport).attempt(UUID.randomUUID());

        assertThat(delivery.getState()).isEqualTo(DeliveryState.RETRYING);
        assertThat(delivery.getNextAttemptAt()).isAfter(NOW);
    }

    private WebhookDelivery chatDelivery() {
        WebhookEndpoint endpoint = new WebhookEndpoint(mock(Project.class), WebhookKind.SLACK,
                "https://hooks.slack.com/...abcd", cipher.encrypt(SLACK_URL), cipher.encrypt("unused"),
                List.of(ImpactNotification.EVENT_TYPE), NOW);
        WebhookDelivery delivery = new WebhookDelivery(endpoint, UUID.randomUUID(), "evt_1",
                ImpactNotification.EVENT_TYPE, Map.of("text", "1 new impact"), NOW);
        when(deliveries.lockById(any())).thenReturn(Optional.of(delivery));
        when(deliveries.findById(any())).thenReturn(Optional.of(delivery));
        return delivery;
    }

    private WebhookService service() {
        Project project = mock(Project.class);
        EntityManager entities = mock(EntityManager.class);
        when(entities.getReference(eq(Project.class), any())).thenReturn(project);
        return new WebhookService(endpoints, deliveries, cipher,
                new UrlCanonicalizer(Set.of(80, 443), new AddressPolicy(false)), mock(AccessPolicy.class), entities,
                clock, properties);
    }

    private WebhookDeliveryService deliveryService(WebhookTransport transport) {
        return new WebhookDeliveryService(deliveries, endpoints, transport, new WebhookSigner(), cipher,
                mock(NotificationService.class), JsonMapper.builder().build(), mock(PlatformTransactionManager.class),
                clock, properties, new SourceRippleMetrics(new SimpleMeterRegistry()));
    }

    private static CreateWebhookRequest request(WebhookKind kind, String url, String secret) {
        return new CreateWebhookRequest(url, List.of(ImpactNotification.EVENT_TYPE), secret, kind);
    }
}
