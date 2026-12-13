package io.sourceripple.unit.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.sourceripple.config.SourceRippleProperties;
import io.sourceripple.entity.WebhookDelivery;
import io.sourceripple.entity.WebhookEndpoint;
import io.sourceripple.entity.enums.WebhookKind;
import io.sourceripple.repository.WebhookDeliveryRepository;
import io.sourceripple.repository.WebhookEndpointRepository;
import io.sourceripple.service.notification.ChangeNotification.Change;
import io.sourceripple.service.notification.ChangeNotification.Target;
import io.sourceripple.service.notification.ChatChannel;
import io.sourceripple.service.notification.ImpactNotification;
import io.sourceripple.service.notification.WebhookChannel;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ChatChannelTest {

    private static final UUID PROJECT = UUID.randomUUID();

    private final List<WebhookDelivery> saved = new ArrayList<>();
    private final WebhookEndpoint webhook = endpoint(WebhookKind.WEBHOOK, "https://hooks.example/receiver");
    private final WebhookEndpoint slack = endpoint(WebhookKind.SLACK, "https://hooks.slack.com/...abcd");
    private final WebhookEndpoint discord = endpoint(WebhookKind.DISCORD, "https://discord.com/...wxyz");
    private final WebhookEndpointRepository endpoints = mock(WebhookEndpointRepository.class);
    private final WebhookDeliveryRepository deliveries = mock(WebhookDeliveryRepository.class);
    private final SourceRippleProperties properties = mock(SourceRippleProperties.class);
    private final Clock clock = Clock.fixed(Instant.EPOCH, ZoneOffset.UTC);

    ChatChannelTest() {
        when(properties.publicBaseUrl()).thenReturn("https://ripple.example");
        when(endpoints.findByProjectIdAndEnabledTrue(PROJECT)).thenReturn(List.of(webhook, slack, discord));
        when(deliveries.save(any())).thenAnswer(call -> {
            saved.add(call.getArgument(0));
            return call.getArgument(0);
        });
    }

    @Test
    void slackAndDiscordGetAChatMessageAndNotTheSignedEvent() {
        new ImpactNotification(new ChatChannel(endpoints, deliveries, properties, clock), change(), target(),
                List.of(new ImpactNotification.Item(UUID.randomUUID(), "billing-api", "params", "MATCHED", "NEW")))
                .send();

        assertThat(saved).extracting(WebhookDelivery::getEndpoint).containsExactly(slack, discord);
        assertThat(saved.get(0).getPayload()).containsKeys("text", "blocks").doesNotContainKey("eventId");
        assertThat(saved.get(1).getPayload()).containsKeys("content", "allowed_mentions");
        assertThat((String) saved.get(1).getPayload().get("content")).contains("/app/changes/");
    }

    @Test
    void theWebhookChannelLeavesChatEndpointsAlone() {
        new ImpactNotification(new WebhookChannel(endpoints, deliveries, properties, clock), change(), target(),
                List.of(new ImpactNotification.Item(UUID.randomUUID(), "billing-api", "params", "MATCHED", "NEW")))
                .send();

        assertThat(saved).extracting(WebhookDelivery::getEndpoint).containsExactly(webhook);
    }

    private static WebhookEndpoint endpoint(WebhookKind kind, String url) {
        List<String> events = List.of(ImpactNotification.EVENT_TYPE);
        return kind == WebhookKind.WEBHOOK
                ? new WebhookEndpoint(null, url, "sealed", events, Instant.EPOCH)
                : new WebhookEndpoint(null, kind, url, "sealed-url", "sealed", events, Instant.EPOCH);
    }

    private static Change change() {
        return new Change(UUID.randomUUID(), UUID.randomUUID(), Instant.parse("2026-12-13T09:00:00Z"));
    }

    private static Target target() {
        return new Target(UUID.randomUUID(), PROJECT, "Payments", "docs.vendor.example/payments");
    }
}
