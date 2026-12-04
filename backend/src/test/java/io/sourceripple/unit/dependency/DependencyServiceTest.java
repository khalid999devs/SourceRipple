package io.sourceripple.unit.dependency;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.sourceripple.dto.dependency.DependencyRequest;
import io.sourceripple.dto.dependency.DependencyResponse;
import io.sourceripple.entity.Dependency;
import io.sourceripple.entity.Project;
import io.sourceripple.entity.Source;
import io.sourceripple.entity.Watch;
import io.sourceripple.entity.enums.ObjectType;
import io.sourceripple.exception.ApiException;
import io.sourceripple.exception.BadRequestException;
import io.sourceripple.exception.ConflictException;
import io.sourceripple.exception.ErrorCode;
import io.sourceripple.exception.UnprocessableException;
import io.sourceripple.repository.DependencyRepository;
import io.sourceripple.repository.WatchRepository;
import io.sourceripple.security.AccessPolicy;
import io.sourceripple.service.dependency.DependencyService;
import io.sourceripple.service.watch.WatchHistoryService;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.json.JsonMapper;

@ExtendWith(MockitoExtension.class)
class DependencyServiceTest {

    private static final UUID PROJECT_ID = UUID.randomUUID();
    private static final UUID WATCH_ID = UUID.randomUUID();
    private static final UUID SOURCE_ID = UUID.randomUUID();
    private static final Instant NOW = Instant.parse("2026-11-20T09:00:00Z");

    @Mock
    private DependencyRepository dependencies;

    @Mock
    private WatchRepository watches;

    @Mock
    private WatchHistoryService history;

    @Mock
    private AccessPolicy access;

    private DependencyService service;
    private Watch watch;

    @BeforeEach
    void setUp() {
        service = new DependencyService(dependencies, watches, history, access, JsonMapper.builder().build(),
                Clock.fixed(NOW, ZoneOffset.UTC));
        watch = mock(Watch.class);
    }

    @Test
    void createNeedsAWatch() {
        DependencyRequest request = request(null, null, Map.of());

        assertThatThrownBy(() -> service.create(PROJECT_ID, request)).isInstanceOf(BadRequestException.class);
    }

    @Test
    void sectionMustExistInTheLatestVersion() {
        whenWatchIsFound();
        Source source = mock(Source.class);
        when(watch.getSource()).thenReturn(source);
        when(source.getId()).thenReturn(SOURCE_ID);
        when(history.hasLatestSection(SOURCE_ID, "payments/parameters")).thenReturn(false);

        assertThatThrownBy(() -> service.create(PROJECT_ID, request(WATCH_ID, "payments/parameters", Map.of())))
                .isInstanceOfSatisfying(UnprocessableException.class,
                        error -> assertThat(error.code()).isEqualTo(ErrorCode.SECTION_NOT_FOUND));
    }

    @Test
    void sameDependencyCannotBeAddedTwice() {
        whenWatchIsFound();
        when(watch.getId()).thenReturn(WATCH_ID);
        when(dependencies.duplicate(WATCH_ID, null, "payment-service", null)).thenReturn(true);

        assertThatThrownBy(() -> service.create(PROJECT_ID, request(WATCH_ID, null, Map.of())))
                .isInstanceOf(ConflictException.class);
        verify(dependencies, never()).saveAndFlush(any());
    }

    @Test
    void metadataLargerThanFourKilobytesIsRejected() {
        whenWatchIsFound();
        Map<String, Object> metadata = Map.of("notes", "x".repeat(5000));

        assertThatThrownBy(() -> service.create(PROJECT_ID, request(WATCH_ID, null, metadata)))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void createTrimsTextAndIsActiveByDefault() {
        whenWatchIsFound();
        when(watch.getId()).thenReturn(WATCH_ID);
        when(watch.getProject()).thenReturn(mock(Project.class));
        when(dependencies.saveAndFlush(any())).thenAnswer(call -> call.getArgument(0));

        DependencyRequest request = new DependencyRequest(WATCH_ID, null, ObjectType.SERVICE,
                "  payment-service  ", "  Payment service ", "   ", Map.of(), null);
        DependencyResponse response = service.create(PROJECT_ID, request);

        assertThat(response.externalId()).isEqualTo("payment-service");
        assertThat(response.displayName()).isEqualTo("Payment service");
        assertThat(response.description()).isNull();
        assertThat(response.active()).isTrue();
        assertThat(response.createdAt()).isEqualTo(NOW);
    }

    @Test
    void dependencyCannotMoveToAnotherWatch() {
        Dependency dependency = mock(Dependency.class);
        UUID dependencyId = UUID.randomUUID();
        when(dependencies.findByIdForUpdate(dependencyId)).thenReturn(Optional.of(dependency));
        when(dependency.getWatch()).thenReturn(watch);
        when(watch.getId()).thenReturn(WATCH_ID);

        assertThatThrownBy(() -> service.update(dependencyId, request(UUID.randomUUID(), null, Map.of())))
                .isInstanceOfSatisfying(ApiException.class,
                        error -> assertThat(error.code()).isEqualTo(ErrorCode.INVALID_TRANSITION));
    }

    private void whenWatchIsFound() {
        when(watches.findInProjectForUpdate(PROJECT_ID, WATCH_ID)).thenReturn(Optional.of(watch));
    }

    private static DependencyRequest request(UUID watchId, String sectionKey, Map<String, Object> metadata) {
        return new DependencyRequest(
                watchId, sectionKey, ObjectType.SERVICE, "payment-service", "Payment service", null, metadata, true);
    }
}
