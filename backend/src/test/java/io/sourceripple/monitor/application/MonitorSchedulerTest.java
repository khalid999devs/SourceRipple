package io.sourceripple.monitor.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.sourceripple.diff.application.ChangeDetectionService;
import io.sourceripple.monitor.domain.BackoffPolicy;
import io.sourceripple.monitor.domain.model.MonitorRun;
import io.sourceripple.monitor.domain.model.RunTrigger;
import io.sourceripple.monitor.domain.repository.MonitorRunRepository;
import io.sourceripple.shared.api.ErrorCode;
import io.sourceripple.shared.api.error.ApiException;
import io.sourceripple.shared.infrastructure.config.SourceRippleProperties;
import io.sourceripple.source.domain.model.Source;
import io.sourceripple.content.domain.SourceKind;
import io.sourceripple.source.domain.model.SourceStatus;
import io.sourceripple.source.domain.repository.SourceRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MonitorSchedulerTest {

    private static final Instant NOW = Instant.parse("2026-11-20T09:00:00Z");
    private static final Duration LEASE = Duration.ofMinutes(2);
    private static final UUID SOURCE_ID = UUID.randomUUID();

    @Mock
    private SourceRepository sources;

    @Mock
    private MonitorRunRepository runs;

    @Mock
    private ChangeDetectionService changes;

    private MonitorScheduler scheduler;

    @BeforeEach
    void setUp() {
        SourceRippleProperties properties = new SourceRippleProperties(null, null, null, null, null,
                new SourceRippleProperties.Scheduler(null, Duration.ofSeconds(30), Duration.ofSeconds(50), 5, LEASE),
                null, null, null, null, null, null);
        scheduler = new MonitorScheduler(sources, runs, changes, Clock.fixed(NOW, ZoneOffset.UTC), properties);
    }

    @Test
    void claimsOnlyWhatTheDueQueryLocksAndLeasesEachSource() {
        Source first = source(null);
        Source second = source(null);
        when(sources.lockDue(NOW, 5)).thenReturn(List.of(first, second));
        when(runs.save(any(MonitorRun.class))).thenAnswer(call -> call.getArgument(0));

        List<MonitorScheduler.Work> work = scheduler.claimDue(RunTrigger.SCHEDULED);

        assertThat(work).hasSize(2).allSatisfy(item -> {
            assertThat(item.leaseUntil()).isEqualTo(NOW.plus(LEASE));
            assertThat(item.trigger()).isEqualTo(RunTrigger.SCHEDULED);
        });
        assertThat(first.getClaimedUntil()).isEqualTo(NOW.plus(LEASE));
        assertThat(second.getClaimedUntil()).isEqualTo(NOW.plus(LEASE));
    }

    @Test
    void leasedSourceIsNotClaimedAgainForABaseline() {
        when(sources.findByIdForUpdate(SOURCE_ID)).thenReturn(Optional.of(source(NOW.plusSeconds(30))));

        MonitorScheduler.Claim claim = scheduler.claimBaseline(SOURCE_ID);

        assertThat(claim.work()).isNull();
        verify(runs, never()).save(any());
    }

    @Test
    void manualCheckOnALeasedSourceIsRateLimited() {
        when(sources.findByIdForUpdate(SOURCE_ID)).thenReturn(Optional.of(source(NOW.plusSeconds(30))));
        when(runs.findFirstBySourceIdAndTriggerOrderByStartedAtDesc(SOURCE_ID, RunTrigger.MANUAL))
                .thenReturn(Optional.empty());

        assertRateLimited(() -> scheduler.claimManual(SOURCE_ID));
    }

    @Test
    void secondManualCheckWithinAMinuteIsRateLimited() {
        Source source = source(null);
        when(sources.findByIdForUpdate(SOURCE_ID)).thenReturn(Optional.of(source));
        when(runs.findFirstBySourceIdAndTriggerOrderByStartedAtDesc(SOURCE_ID, RunTrigger.MANUAL))
                .thenReturn(Optional.of(new MonitorRun(source, RunTrigger.MANUAL, NOW.minusSeconds(20))));

        assertRateLimited(() -> scheduler.claimManual(SOURCE_ID));
    }

    @Test
    void nextCheckJitterStaysWithinTenPercentOfTheInterval() {
        BackoffPolicy policy = new BackoffPolicy(new Random(42));
        long interval = Duration.ofHours(6).toSeconds();

        for (int i = 0; i < 500; i++) {
            long offset = Duration.between(NOW, policy.nextCheckAt(NOW, interval)).toSeconds();
            assertThat(offset).isBetween(interval - interval / 10, interval + interval / 10);
        }
    }

    private static Source source(Instant claimedUntil) {
        Source source = new Source(null, "https://docs.vendor.example/payments", SourceKind.HTML, SourceStatus.ACTIVE,
                21_600L, NOW);
        if (claimedUntil != null) {
            source.claimUntil(claimedUntil);
        }
        return source;
    }

    private static void assertRateLimited(Runnable call) {
        assertThatThrownBy(call::run)
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).code())
                .isEqualTo(ErrorCode.CHECK_RATE_LIMITED);
    }
}
