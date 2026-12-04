package io.sourceripple.unit.watch;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.sourceripple.dto.watch.UpdateWatchRequest;
import io.sourceripple.entity.Organization;
import io.sourceripple.entity.Project;
import io.sourceripple.entity.Source;
import io.sourceripple.entity.User;
import io.sourceripple.entity.Watch;
import io.sourceripple.entity.enums.WatchMode;
import io.sourceripple.entity.enums.WatchStatus;
import io.sourceripple.exception.ConflictException;
import io.sourceripple.exception.ErrorCode;
import io.sourceripple.repository.ProjectRepository;
import io.sourceripple.repository.WatchRepository;
import io.sourceripple.security.AccessPolicy;
import io.sourceripple.service.fetch.UrlCanonicalizer;
import io.sourceripple.service.monitor.MonitorService;
import io.sourceripple.service.watch.SourceCapacity;
import io.sourceripple.service.watch.WatchCreationStore;
import io.sourceripple.service.watch.WatchInputRules;
import io.sourceripple.service.watch.WatchScheduling;
import io.sourceripple.service.watch.WatchService;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class WatchServiceTest {

    private static final UUID PROJECT_ID = UUID.randomUUID();
    private static final UUID SOURCE_ID = UUID.randomUUID();
    private static final UUID WATCH_ID = UUID.randomUUID();
    private static final Instant NOW = Instant.parse("2026-11-20T09:00:00Z");

    @Mock
    private WatchRepository watches;

    @Mock
    private ProjectRepository projects;

    @Mock
    private AccessPolicy access;

    @Mock
    private WatchScheduling scheduling;

    @Mock
    private WatchInputRules inputRules;

    @Mock
    private SourceCapacity capacity;

    @Mock
    private WatchCreationStore creation;

    @Mock
    private MonitorService monitor;

    @Mock
    private UrlCanonicalizer canonicalizer;

    private WatchService service;
    private Project project;
    private Source source;

    @BeforeEach
    void setUp() {
        service = new WatchService(
                watches, access, scheduling, projects, inputRules, capacity, creation, monitor, canonicalizer);
        project = new Project(mock(Organization.class), "Shop", "shop", null, NOW);
        source = mock(Source.class);
    }

    @Test
    void pausingAnActiveWatchRefreshesTheSchedule() {
        Watch watch = watch(WatchStatus.ACTIVE);
        loadForUpdate(watch);

        service.update(WATCH_ID, statusChange(WatchStatus.PAUSED));

        assertThat(watch.getStatus()).isEqualTo(WatchStatus.PAUSED);
        verify(scheduling).refresh(source);
    }

    @Test
    void onlyActiveAndPausedCanBeRequested() {
        loadForUpdate(watch(WatchStatus.ACTIVE));

        assertThatThrownBy(() -> service.update(WATCH_ID, statusChange(WatchStatus.ERROR)))
                .isInstanceOfSatisfying(ConflictException.class,
                        error -> assertThat(error.code()).isEqualTo(ErrorCode.INVALID_TRANSITION));
    }

    @Test
    void watchOfAnArchivedProjectCannotBeResumed() {
        Watch watch = watch(WatchStatus.PAUSED);
        project.archive(NOW);
        loadForUpdate(watch);

        assertThatThrownBy(() -> service.update(WATCH_ID, statusChange(WatchStatus.ACTIVE)))
                .isInstanceOf(ConflictException.class);
        assertThat(watch.getStatus()).isEqualTo(WatchStatus.PAUSED);
    }

    @Test
    void archivingAProjectPausesItsActiveWatches() {
        Watch watch = watch(WatchStatus.ACTIVE);
        when(watches.findSourceIds(PROJECT_ID)).thenReturn(List.of(SOURCE_ID));
        when(scheduling.lockSource(SOURCE_ID)).thenReturn(source);
        when(watches.findByProjectIdAndSourceId(PROJECT_ID, SOURCE_ID)).thenReturn(Optional.of(watch));

        service.pauseWatchesOfArchivedProject(PROJECT_ID);

        assertThat(watch.getStatus()).isEqualTo(WatchStatus.PAUSED);
        verify(scheduling).refresh(source);
    }

    @Test
    void deletingAWatchRefreshesItsSourceSchedule() {
        Watch watch = watch(WatchStatus.ACTIVE);
        when(watches.findSourceIdById(WATCH_ID)).thenReturn(Optional.of(SOURCE_ID));
        when(scheduling.lockSource(SOURCE_ID)).thenReturn(source);
        when(watches.findById(WATCH_ID)).thenReturn(Optional.of(watch));

        service.delete(WATCH_ID);

        verify(watches).delete(watch);
        verify(scheduling).refresh(source);
    }

    private Watch watch(WatchStatus status) {
        return new Watch(project, source, "Payments docs", WatchMode.WHOLE_PAGE, List.of(), 24, true, status,
                mock(User.class), NOW);
    }

    private void loadForUpdate(Watch watch) {
        when(watches.findProjectIdById(WATCH_ID)).thenReturn(Optional.of(PROJECT_ID));
        when(projects.findByIdForUpdate(PROJECT_ID)).thenReturn(Optional.of(project));
        when(watches.findSourceIdById(WATCH_ID)).thenReturn(Optional.of(SOURCE_ID));
        when(scheduling.lockSource(SOURCE_ID)).thenReturn(source);
        when(watches.findById(WATCH_ID)).thenReturn(Optional.of(watch));
    }

    private static UpdateWatchRequest statusChange(WatchStatus status) {
        return new UpdateWatchRequest(null, null, null, null, null, status);
    }
}
