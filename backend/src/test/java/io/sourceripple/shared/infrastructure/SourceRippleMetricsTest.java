package io.sourceripple.shared.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import io.micrometer.prometheusmetrics.PrometheusConfig;
import io.micrometer.prometheusmetrics.PrometheusMeterRegistry;
import java.time.Duration;
import org.junit.jupiter.api.Test;

class SourceRippleMetricsTest {

    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();
    private final SourceRippleMetrics metrics = new SourceRippleMetrics(registry);

    @Test
    void impactCounterIsExportedUnderTheNameTheDashboardQueries() {
        PrometheusMeterRegistry prometheus = new PrometheusMeterRegistry(PrometheusConfig.DEFAULT);
        new SourceRippleMetrics(prometheus).recordImpactCreated("MATCHED");

        assertThat(prometheus.scrape()).contains("sourceripple_impacts_total{confidence=\"MATCHED\"} 1.0");
    }

    @Test
    void registersAllExpectedImpactConfidenceAndReviewSeries() {
        metrics.recordImpactCreated("matched");
        metrics.recordImpactCreated("UNCERTAIN");

        assertThat(registry.get("sourceripple.impacts")
                        .tag("confidence", "MATCHED")
                        .counter()
                        .count())
                .isEqualTo(1.0);
        assertThat(registry.get("sourceripple.impacts")
                        .tag("confidence", "UNCERTAIN")
                        .counter()
                        .count())
                .isEqualTo(1.0);

        metrics.recordImpactReview("NEW");
        metrics.recordImpactReview("INVESTIGATING");
        metrics.recordImpactReview("RESOLVED");
        metrics.recordImpactReview("DISMISSED");

        for (String status : new String[] {"NEW", "INVESTIGATING", "RESOLVED", "DISMISSED"}) {
            assertThat(registry.get("sourceripple.impact.reviews")
                            .tag("status", status)
                            .counter()
                            .count())
                    .isEqualTo(1.0);
        }
    }

    @Test
    void recordsMonitorChecksWebhooksTimersAndGauges() {
        metrics.recordMonitorCheck("CHANGED", "SCHEDULED");
        metrics.recordWebhookDelivery("DELIVERED");
        metrics.recordChangesDetected(3);
        metrics.fetchDuration().record(Duration.ofMillis(120));
        metrics.webhookDeliveryDuration().record(Duration.ofMillis(50));
        metrics.schedulerTickDuration().record(Duration.ofMillis(200));
        metrics.setSourcesDue(4);
        metrics.setSourcesFailing(1);
        metrics.setWatchesActive(9);

        assertThat(registry.get("sourceripple.monitor.checks")
                        .tag("outcome", "CHANGED")
                        .tag("trigger", "SCHEDULED")
                        .counter()
                        .count())
                .isEqualTo(1.0);
        assertThat(registry.get("sourceripple.webhook.deliveries")
                        .tag("result", "DELIVERED")
                        .counter()
                        .count())
                .isEqualTo(1.0);
        assertThat(registry.get("sourceripple.changes.detected").counter().count())
                .isEqualTo(3.0);
        assertThat(registry.get("sourceripple.fetch.duration").timer().count()).isEqualTo(1L);
        assertThat(registry.get("sourceripple.webhook.delivery.duration").timer().count())
                .isEqualTo(1L);
        assertThat(registry.get("sourceripple.scheduler.tick.duration").timer().count())
                .isEqualTo(1L);
        assertThat(registry.get("sourceripple.sources.due").gauge().value()).isEqualTo(4.0);
        assertThat(registry.get("sourceripple.sources.failing").gauge().value()).isEqualTo(1.0);
        assertThat(registry.get("sourceripple.watches.active").gauge().value()).isEqualTo(9.0);
    }

    @Test
    void rejectsUnknownTagValuesInsteadOfSilentlyMisclassifying() {
        assertThatThrownBy(() -> metrics.recordImpactCreated("HIGH")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> metrics.recordImpactReview("APPROVED")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> metrics.recordMonitorCheck("UNKNOWN", "MANUAL"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> metrics.recordWebhookDelivery("UNKNOWN")).isInstanceOf(IllegalArgumentException.class);
    }
}
