package io.sourceripple.source.application.watch;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import io.sourceripple.identity.application.access.AccessPolicy;
import io.sourceripple.identity.domain.UserRepository;
import io.sourceripple.shared.api.ErrorCode;
import io.sourceripple.shared.api.error.ApiException;
import io.sourceripple.shared.infrastructure.config.SourceRippleProperties;
import io.sourceripple.source.api.dto.watch.CreateWatchRequest;
import io.sourceripple.source.application.watch.create.WatchCreationStore;
import io.sourceripple.source.application.watch.policy.SourceCapacity;
import io.sourceripple.source.application.watch.policy.WatchInputRules;
import io.sourceripple.source.domain.CanonicalUrl;
import io.sourceripple.source.domain.UrlCanonicalizer;
import io.sourceripple.source.domain.model.Source;
import io.sourceripple.source.domain.model.Watch;
import io.sourceripple.source.domain.model.WatchMode;
import io.sourceripple.source.domain.model.WatchStatus;
import io.sourceripple.source.domain.repository.SourceRepository;
import io.sourceripple.source.domain.repository.WatchRepository;
import io.sourceripple.workspace.domain.Organization;
import io.sourceripple.workspace.domain.Project;
import io.sourceripple.workspace.domain.ProjectRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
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

    private static final Instant NOW = Instant.parse("2026-11-20T09:00:00Z");
    private static final String URL = "https://docs.vendor.example/payments";
    private static final UUID PROJECT_ID = UUID.randomUUID();
    private static final UUID ORGANIZATION_ID = UUID.randomUUID();
    private static final UUID USER_ID = UUID.randomUUID();

    @Mock
    private WatchRepository watches;

    @Mock
    private SourceRepository sources;

    @Mock
    private ProjectRepository projects;

    @Mock
    private UserRepository users;

    @Mock
    private AccessPolicy access;

    @Mock
    private WatchScheduling scheduling;

    @Mock
    private SourceCapacity capacity;

    @Mock
    private BaselineRunner baselineRunner;

    @Mock
    private UrlCanonicalizer canonicalizer;

    private WatchService service;

    @BeforeEach
    void setUp() {
        SourceRippleProperties properties = new SourceRippleProperties(null, null, null, null, null, null, null,
                new SourceRippleProperties.Watches(24, 6, 10, 20, 100, 50), null, null, null, null);
        WatchInputRules rules = new WatchInputRules(properties);
        WatchCreationStore creation = new WatchCreationStore(projects, users, sources, watches, rules, capacity,
                properties, Clock.fixed(NOW, ZoneOffset.UTC));
        service = new WatchService(watches, access, scheduling, projects, rules, capacity, creation, baselineRunner,
                canonicalizer);
    }

    @Test
    void twentyFirstWatchInAProjectExceedsTheQuota() {
        givenNewUrlInProject();
        when(watches.countByProjectId(PROJECT_ID)).thenReturn(20L);

        assertCode(() -> service.create(PROJECT_ID, request(24), USER_ID), ErrorCode.QUOTA_EXCEEDED);
        verifyNoInteractions(baselineRunner);
    }

    @Test
    void hundredAndFirstWatchInAnOrganizationExceedsTheQuota() {
        givenNewUrlInProject();
        when(watches.countByProjectId(PROJECT_ID)).thenReturn(3L);
        when(watches.countByProjectOrganizationId(ORGANIZATION_ID)).thenReturn(100L);

        assertCode(() -> service.create(PROJECT_ID, request(24), USER_ID), ErrorCode.QUOTA_EXCEEDED);
        verifyNoInteractions(baselineRunner);
    }

    @Test
    void intervalBelowTheMinimumIsRejectedBeforeAnythingIsLocked() {
        when(canonicalizer.canonicalize(anyString())).thenReturn(new CanonicalUrl(URL, "https", "docs.vendor.example", 443));

        assertCode(() -> service.create(PROJECT_ID, request(2), USER_ID), ErrorCode.INTERVAL_TOO_SHORT);
        verifyNoInteractions(projects, capacity, baselineRunner);
    }

    @Test
    void secondWatchOnTheSameSourceInAProjectIsADuplicate() {
        givenNewUrlInProject();
        UUID sourceId = UUID.randomUUID();
        Source source = mock(Source.class);
        when(source.getId()).thenReturn(sourceId);
        when(sources.findIdByOrganizationAndCanonicalUrl(ORGANIZATION_ID, URL)).thenReturn(Optional.of(sourceId));
        when(sources.findByIdForUpdate(sourceId)).thenReturn(Optional.of(source));
        when(watches.existsByProjectIdAndSourceId(PROJECT_ID, sourceId)).thenReturn(true);

        assertCode(() -> service.create(PROJECT_ID, request(24), USER_ID), ErrorCode.DUPLICATE_WATCH);
        verifyNoInteractions(baselineRunner);
    }

    @Test
    void archivingAProjectPausesItsActiveWatches() {
        UUID sourceId = UUID.randomUUID();
        Source source = mock(Source.class);
        Watch watch = new Watch(mock(Project.class), source, null, WatchMode.WHOLE_PAGE, List.of(), 24, true,
                WatchStatus.ACTIVE, null, NOW);
        when(watches.findSourceIds(PROJECT_ID)).thenReturn(List.of(sourceId));
        when(scheduling.lockSource(sourceId)).thenReturn(source);
        when(watches.findByProjectIdAndSourceId(PROJECT_ID, sourceId)).thenReturn(Optional.of(watch));

        new WatchArchiveHandler(watches, scheduling).onArchived(PROJECT_ID);

        assertThat(watch.getStatus()).isEqualTo(WatchStatus.PAUSED);
        verify(scheduling).refresh(source);
    }

    private void givenNewUrlInProject() {
        Organization organization = mock(Organization.class);
        when(organization.getId()).thenReturn(ORGANIZATION_ID);
        when(canonicalizer.canonicalize(anyString())).thenReturn(new CanonicalUrl(URL, "https", "docs.vendor.example", 443));
        when(projects.findByIdForUpdate(PROJECT_ID))
                .thenReturn(Optional.of(new Project(organization, "Checkout", "checkout", null, NOW)));
    }

    private static CreateWatchRequest request(int intervalHours) {
        return new CreateWatchRequest(URL, null, WatchMode.WHOLE_PAGE, List.of(), intervalHours, true);
    }

    private static void assertCode(Runnable call, ErrorCode code) {
        assertThatThrownBy(call::run)
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).code())
                .isEqualTo(code);
    }
}
