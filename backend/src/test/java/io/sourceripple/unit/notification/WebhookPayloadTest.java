package io.sourceripple.unit.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.sourceripple.config.SourceRippleProperties;
import io.sourceripple.entity.WebhookDelivery;
import io.sourceripple.entity.WebhookEndpoint;
import io.sourceripple.repository.WebhookDeliveryRepository;
import io.sourceripple.repository.WebhookEndpointRepository;
import io.sourceripple.service.notification.ChangeNotification;
import io.sourceripple.service.notification.ChangeNotification.Change;
import io.sourceripple.service.notification.ChangeNotification.Target;
import io.sourceripple.service.notification.ImpactNotification;
import io.sourceripple.service.notification.SourceChangeNotification;
import io.sourceripple.service.notification.WebhookChannel;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class WebhookPayloadTest {

    private static final UUID CHANGE_ID = UUID.fromString("0b9f1c2e-6a59-4d3a-9d61-1f6f0c1b2a10");
    private static final UUID PROJECT_ID = UUID.fromString("5d2a7e40-3c11-4b8e-8f0a-6a2c9d1e4b77");

    private final List<WebhookDelivery> saved = new ArrayList<>();
    private final WebhookChannel channel = channel("https://ripple.example/");

    @Test
    void anImpactPayloadLinksToTheApiAndToTheChangePage() {
        new ImpactNotification(channel, change(), target(), List.of(new ImpactNotification.Item(
                UUID.randomUUID(), "billing-api", "params", "MATCHED", "NEW"))).send();

        assertLinks(ImpactNotification.EVENT_TYPE);
    }

    @Test
    void aSourceChangePayloadLinksToTheApiAndToTheChangePage() {
        new SourceChangeNotification(channel, change(), target(), UUID.randomUUID(), List.of("params")).send();

        assertLinks(SourceChangeNotification.EVENT_TYPE);
    }

    private void assertLinks(String eventType) {
        assertThat(saved).singleElement().satisfies(delivery -> {
            Map<String, Object> payload = delivery.getPayload();
            assertThat(payload).containsEntry("type", eventType);
            assertThat(payload).containsEntry("evidenceUrl", "https://ripple.example/api/v1/changes/" + CHANGE_ID);
            assertThat(payload).containsEntry("changeUrl",
                    "https://ripple.example/app/changes/" + CHANGE_ID + "?project=" + PROJECT_ID);
        });
    }

    private WebhookChannel channel(String publicBaseUrl) {
        WebhookEndpointRepository endpoints = mock(WebhookEndpointRepository.class);
        WebhookDeliveryRepository deliveries = mock(WebhookDeliveryRepository.class);
        SourceRippleProperties properties = mock(SourceRippleProperties.class);
        WebhookEndpoint endpoint = new WebhookEndpoint(null, "https://hooks.example/receiver", "secret",
                List.of(ImpactNotification.EVENT_TYPE, SourceChangeNotification.EVENT_TYPE), Instant.EPOCH);

        when(properties.publicBaseUrl()).thenReturn(publicBaseUrl);
        when(endpoints.findByProjectIdAndEnabledTrue(PROJECT_ID)).thenReturn(List.of(endpoint));
        when(deliveries.save(any())).thenAnswer(call -> {
            saved.add(call.getArgument(0));
            return call.getArgument(0);
        });

        return new WebhookChannel(endpoints, deliveries, properties, Clock.fixed(Instant.EPOCH, ZoneOffset.UTC));
    }

    private static Change change() {
        return new ChangeNotification.Change(CHANGE_ID, UUID.randomUUID(), Instant.parse("2026-12-13T09:00:00Z"));
    }

    private static Target target() {
        return new Target(UUID.randomUUID(), PROJECT_ID, "Payments", "https://docs.vendor.example/payments");
    }
}
