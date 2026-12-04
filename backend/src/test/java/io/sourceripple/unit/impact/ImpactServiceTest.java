package io.sourceripple.unit.impact;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import io.sourceripple.entity.ChangeEvent;
import io.sourceripple.entity.Dependency;
import io.sourceripple.entity.Impact;
import io.sourceripple.entity.Project;
import io.sourceripple.entity.Watch;
import io.sourceripple.entity.enums.ChangeType;
import io.sourceripple.entity.enums.MatchConfidence;
import io.sourceripple.entity.enums.MatchState;
import io.sourceripple.repository.ChangeEventSectionRepository;
import io.sourceripple.repository.DependencyRepository;
import io.sourceripple.repository.ImpactRepository;
import io.sourceripple.repository.UserRepository;
import io.sourceripple.security.AccessPolicy;
import io.sourceripple.service.SourceRippleMetrics;
import io.sourceripple.service.change.SectionDiffService.ChangedSection;
import io.sourceripple.service.impact.ImpactService;
import jakarta.persistence.EntityManager;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class ImpactServiceTest {

    @Test
    @SuppressWarnings("unchecked")
    void flagsOnlyDependenciesOnTheChangedSectionAcrossProjects() {
        DependencyRepository dependencies = mock(DependencyRepository.class);
        ImpactRepository impacts = mock(ImpactRepository.class);
        EntityManager entities = mock(EntityManager.class);
        UUID eventId = UUID.randomUUID();
        UUID sourceId = UUID.randomUUID();
        Project payments = mock(Project.class);
        Project mobile = mock(Project.class);
        Project fitness = mock(Project.class);
        Dependency paymentService = dependency(payments, "payments");
        Dependency checkout = dependency(mobile, "payments");
        Dependency nutrition = dependency(fitness, "nutrition");
        when(entities.getReference(ChangeEvent.class, eventId)).thenReturn(mock(ChangeEvent.class));
        when(dependencies.findActiveTargets(sourceId)).thenReturn(List.of(paymentService, checkout, nutrition));
        ImpactService service = new ImpactService(
                dependencies,
                impacts,
                mock(ChangeEventSectionRepository.class),
                mock(UserRepository.class),
                entities,
                mock(AccessPolicy.class),
                Clock.fixed(Instant.parse("2026-11-20T09:00:00Z"), ZoneOffset.UTC),
                new SourceRippleMetrics(new SimpleMeterRegistry()));

        service.createImpacts(eventId, sourceId, List.of(section(ChangeType.MODIFIED, MatchState.MATCHED)));

        ArgumentCaptor<List<Impact>> saved = ArgumentCaptor.forClass(List.class);
        verify(impacts).saveAll(saved.capture());
        assertThat(saved.getValue()).extracting(Impact::getDependency).containsExactly(paymentService, checkout);
        assertThat(saved.getValue()).extracting(Impact::getProject).containsExactly(payments, mobile);
    }

    @Test
    void wholePageUsesAnyChangeAndSectionDependenciesUseTheirOwnEvidence() {
        var changes = Map.of("payments", section(ChangeType.MODIFIED, MatchState.MATCHED));
        assertThat(ImpactService.classify(null, changes)).isEqualTo(MatchConfidence.MATCHED);
        assertThat(ImpactService.classify("payments", changes)).isEqualTo(MatchConfidence.MATCHED);
        assertThat(ImpactService.classify("other", changes)).isNull();
        assertThat(ImpactService.classify(null, Map.of())).isNull();
    }

    private static Dependency dependency(Project project, String sectionKey) {
        Watch watch = mock(Watch.class);
        when(watch.getProject()).thenReturn(project);
        Dependency dependency = mock(Dependency.class);
        when(dependency.getSectionKey()).thenReturn(sectionKey);
        when(dependency.getWatch()).thenReturn(watch);
        return dependency;
    }

    private static ChangedSection section(ChangeType type, MatchState state) {
        return new ChangedSection("payments", "Payments", type, state, "old", "new", List.of());
    }
}
