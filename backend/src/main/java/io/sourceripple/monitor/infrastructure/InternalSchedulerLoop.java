package io.sourceripple.monitor.infrastructure;

import io.sourceripple.monitor.application.MonitorService;
import io.sourceripple.monitor.domain.model.RunTrigger;
import io.sourceripple.shared.infrastructure.config.SourceRippleProperties;
import io.sourceripple.shared.infrastructure.config.SourceRippleProperties.SchedulerMode;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@EnableScheduling
class InternalSchedulerLoop {

    private final MonitorService monitors;
    private final SourceRippleProperties.Scheduler scheduler;

    InternalSchedulerLoop(MonitorService monitors, SourceRippleProperties properties) {
        this.monitors = monitors;
        this.scheduler = properties.scheduler();
    }

    @EventListener(ApplicationReadyEvent.class)
    void initGauges() {
        monitors.refreshGauges();
    }

    @Scheduled(fixedDelayString = "${sourceripple.scheduler.loop-interval}")
    void tick() {
        if (scheduler.mode() != SchedulerMode.EXTERNAL) {
            monitors.runDueWork(scheduler.tickBudget(), RunTrigger.SCHEDULED);
        }
    }
}
