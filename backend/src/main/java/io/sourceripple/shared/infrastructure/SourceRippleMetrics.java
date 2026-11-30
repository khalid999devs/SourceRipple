package io.sourceripple.shared.infrastructure;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Component;

@Component
public class SourceRippleMetrics {

    private final Counter checksSuccess;
    private final Counter checksFailure;
    private final Counter checksManual;
    private final Counter checksScheduled;
    private final Timer fetchDuration;
    private final Counter changesDetected;
    private final Counter impactsHigh;
    private final Counter impactsMedium;
    private final Counter impactsLow;
    private final Counter reviewsApproved;
    private final Counter reviewsRejected;
    private final Counter reviewsPending;
    private final Counter webhookSuccess;
    private final Counter webhookFailure;
    private final Timer webhookDeliveryDuration;
    private final Timer schedulerTickDuration;

    private final AtomicLong sourcesDue = new AtomicLong(0);
    private final AtomicLong sourcesFailing = new AtomicLong(0);
    private final AtomicLong watchesActive = new AtomicLong(0);

    public SourceRippleMetrics(MeterRegistry registry) {
        this.checksSuccess = Counter.builder("sourceripple.monitor.checks")
                .tag("outcome", "success")
                .tag("trigger", "scheduled")
                .description("Monitor checks completed")
                .register(registry);

        this.checksFailure = Counter.builder("sourceripple.monitor.checks")
                .tag("outcome", "failure")
                .tag("trigger", "scheduled")
                .description("Monitor checks completed")
                .register(registry);

        this.checksManual = Counter.builder("sourceripple.monitor.checks")
                .tag("outcome", "success")
                .tag("trigger", "manual")
                .description("Monitor checks completed")
                .register(registry);

        this.checksScheduled = Counter.builder("sourceripple.monitor.checks")
                .tag("outcome", "failure")
                .tag("trigger", "manual")
                .description("Monitor checks completed")
                .register(registry);

        this.fetchDuration = Timer.builder("sourceripple.fetch.duration")
                .description("Time to fetch and decode a remote page")
                .publishPercentileHistogram()
                .register(registry);

        this.changesDetected = Counter.builder("sourceripple.changes.detected")
                .description("Sections that changed between two fetches")
                .register(registry);

        this.impactsHigh = Counter.builder("sourceripple.impacts.created")
                .tag("confidence", "high")
                .description("Impact records created")
                .register(registry);

        this.impactsMedium = Counter.builder("sourceripple.impacts.created")
                .tag("confidence", "medium")
                .description("Impact records created")
                .register(registry);

        this.impactsLow = Counter.builder("sourceripple.impacts.created")
                .tag("confidence", "low")
                .description("Impact records created")
                .register(registry);

        this.reviewsApproved = Counter.builder("sourceripple.impact.reviews")
                .tag("status", "approved")
                .description("Impact review decisions")
                .register(registry);

        this.reviewsRejected = Counter.builder("sourceripple.impact.reviews")
                .tag("status", "rejected")
                .description("Impact review decisions")
                .register(registry);

        this.reviewsPending = Counter.builder("sourceripple.impact.reviews")
                .tag("status", "pending")
                .description("Impact review decisions")
                .register(registry);

        this.webhookSuccess = Counter.builder("sourceripple.webhook.deliveries")
                .tag("result", "success")
                .description("Webhook delivery attempts")
                .register(registry);

        this.webhookFailure = Counter.builder("sourceripple.webhook.deliveries")
                .tag("result", "failure")
                .description("Webhook delivery attempts")
                .register(registry);

        this.webhookDeliveryDuration = Timer.builder("sourceripple.webhook.delivery.duration")
                .description("End-to-end time for one webhook delivery attempt")
                .publishPercentileHistogram()
                .register(registry);

        this.schedulerTickDuration = Timer.builder("sourceripple.scheduler.tick.duration")
                .description("Time for one scheduler loop tick")
                .publishPercentileHistogram()
                .register(registry);

        Gauge.builder("sourceripple.sources.due", sourcesDue, AtomicLong::get)
                .description("Sources whose next check is now overdue")
                .register(registry);

        Gauge.builder("sourceripple.sources.failing", sourcesFailing, AtomicLong::get)
                .description("Sources that failed their last fetch")
                .register(registry);

        Gauge.builder("sourceripple.watches.active", watchesActive, AtomicLong::get)
                .description("Active watches across all sources")
                .register(registry);
    }

    public void recordCheckSuccess(boolean manual) {
        if (manual) {
            checksManual.increment();
        } else {
            checksSuccess.increment();
        }
    }

    public void recordCheckFailure(boolean manual) {
        if (manual) {
            checksScheduled.increment();
        } else {
            checksFailure.increment();
        }
    }

    public Timer fetchDuration() {
        return fetchDuration;
    }

    public void recordChangesDetected(int count) {
        changesDetected.increment(count);
    }

    public void recordImpactCreated(String confidence) {
        switch (confidence.toLowerCase()) {
            case "high" -> impactsHigh.increment();
            case "medium" -> impactsMedium.increment();
            default -> impactsLow.increment();
        }
    }

    public void recordImpactReview(String status) {
        switch (status.toLowerCase()) {
            case "approved" -> reviewsApproved.increment();
            case "rejected" -> reviewsRejected.increment();
            default -> reviewsPending.increment();
        }
    }

    public void recordWebhookDelivery(boolean success) {
        if (success) {
            webhookSuccess.increment();
        } else {
            webhookFailure.increment();
        }
    }

    public Timer webhookDeliveryDuration() {
        return webhookDeliveryDuration;
    }

    public Timer schedulerTickDuration() {
        return schedulerTickDuration;
    }

    public void setSourcesDue(long count) {
        sourcesDue.set(count);
    }

    public void setSourcesFailing(long count) {
        sourcesFailing.set(count);
    }

    public void setWatchesActive(long count) {
        watchesActive.set(count);
    }
}
