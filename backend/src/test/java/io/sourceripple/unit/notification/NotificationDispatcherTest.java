package io.sourceripple.unit.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.sourceripple.entity.Dependency;
import io.sourceripple.entity.Impact;
import io.sourceripple.entity.Organization;
import io.sourceripple.entity.Project;
import io.sourceripple.entity.Watch;
import io.sourceripple.entity.enums.MatchConfidence;
import io.sourceripple.entity.enums.ReviewStatus;
import io.sourceripple.entity.enums.WatchMode;
import io.sourceripple.service.notification.ChangeNotification;
import io.sourceripple.service.notification.ChangeNotification.Change;
import io.sourceripple.service.notification.ImpactNotification;
import io.sourceripple.service.notification.NotificationChannel;
import io.sourceripple.service.notification.NotificationDispatcher;
import io.sourceripple.service.notification.SourceChangeNotification;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class NotificationDispatcherTest {

    private static final Change CHANGE = new Change(UUID.randomUUID(), UUID.randomUUID(),
            Instant.parse("2026-11-20T09:00:00Z"));

    private final RecordingChannel inApp = new RecordingChannel();
    private final RecordingChannel webhooks = new RecordingChannel();
    private final NotificationDispatcher dispatcher = new NotificationDispatcher(List.of(inApp, webhooks));

    @Test
    void bothNotificationKindsReachBothChannels() {
        Project project = project("E-commerce");
        Watch watch = watch(project, WatchMode.WHOLE_PAGE, List.of());

        dispatcher.dispatchChange(CHANGE, "https://docs.vendor.example/payments", List.of(watch),
                List.of(impact(project)), Set.of("payments/parameters"));

        for (RecordingChannel channel : List.of(inApp, webhooks)) {
            assertThat(channel.sent).extracting(ChangeNotification::getClass)
                    .containsExactly(ImpactNotification.class, SourceChangeNotification.class);
        }

        ChangeNotification impact = inApp.sent.getFirst();
        assertThat(impact.message()).isEqualTo("1 new impact in E-commerce from Payments API docs");
        assertThat(impact.eventType()).isEqualTo("impact.detected");
        assertThat(inApp.sent.get(1).eventType()).isEqualTo("source.changed");
    }

    @Test
    void sectionsWatchIsNotifiedOnlyWhenOneOfItsSectionsChanged() {
        Project project = project("Fitness App");
        Watch watch = watch(project, WatchMode.SECTIONS, List.of("nutrition/endpoints"));

        dispatcher.dispatchChange(CHANGE, "https://docs.vendor.example/nutrition", List.of(watch), List.of(),
                Set.of("nutrition/footer"));

        assertThat(inApp.sent).isEmpty();
        assertThat(webhooks.sent).isEmpty();
    }

    private static Project project(String name) {
        Organization organization = mock(Organization.class);
        when(organization.getId()).thenReturn(UUID.randomUUID());
        Project project = mock(Project.class);
        when(project.getId()).thenReturn(UUID.randomUUID());
        when(project.getName()).thenReturn(name);
        when(project.getOrganization()).thenReturn(organization);
        return project;
    }

    private static Watch watch(Project project, WatchMode mode, List<String> sections) {
        Watch watch = mock(Watch.class);
        when(watch.getId()).thenReturn(UUID.randomUUID());
        when(watch.getProject()).thenReturn(project);
        when(watch.getName()).thenReturn("Payments API docs");
        when(watch.getMode()).thenReturn(mode);
        when(watch.getSectionKeys()).thenReturn(sections);
        when(watch.isNotifyOnChange()).thenReturn(true);
        return watch;
    }

    private static Impact impact(Project project) {
        Dependency dependency = mock(Dependency.class);
        when(dependency.getExternalId()).thenReturn("payment-service");
        when(dependency.getSectionKey()).thenReturn("payments/parameters");
        Impact impact = mock(Impact.class);
        when(impact.getId()).thenReturn(UUID.randomUUID());
        when(impact.getProject()).thenReturn(project);
        when(impact.getDependency()).thenReturn(dependency);
        when(impact.getMatchConfidence()).thenReturn(MatchConfidence.MATCHED);
        when(impact.getReviewStatus()).thenReturn(ReviewStatus.NEW);
        return impact;
    }

    private static final class RecordingChannel implements NotificationChannel {

        private final List<ChangeNotification> sent = new ArrayList<>();

        @Override
        public void deliver(ChangeNotification notification) {
            sent.add(notification);
        }
    }
}
