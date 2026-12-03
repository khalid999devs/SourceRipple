package io.sourceripple.impact.application.triage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.sourceripple.diff.application.sections.SectionDiffService.ChangedSection;
import io.sourceripple.diff.domain.model.ChangeEvent;
import io.sourceripple.diff.domain.model.ChangeType;
import io.sourceripple.diff.domain.model.MatchState;
import io.sourceripple.impact.domain.model.Dependency;
import io.sourceripple.impact.domain.model.Impact;
import io.sourceripple.impact.domain.model.MatchConfidence;
import io.sourceripple.impact.domain.repository.DependencyRepository;
import io.sourceripple.impact.domain.repository.ImpactRepository;
import io.sourceripple.source.domain.model.Watch;
import io.sourceripple.workspace.domain.Project;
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
        ImpactService service = new ImpactService(dependencies, impacts, entities,
                Clock.fixed(Instant.parse("2026-11-20T09:00:00Z"), ZoneOffset.UTC));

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

    @Test
    void marksFuzzyAndMissingSectionsUncertain() {
        assertThat(ImpactService.classify("payments", Map.of("payments",
                section(ChangeType.MODIFIED, MatchState.UNCERTAIN)))).isEqualTo(MatchConfidence.UNCERTAIN);
        assertThat(ImpactService.classify("payments", Map.of("payments",
                section(ChangeType.REMOVED, MatchState.MISSING)))).isEqualTo(MatchConfidence.UNCERTAIN);
        assertThat(ImpactService.classify("payments", Map.of("payments",
                section(ChangeType.REMOVED, MatchState.MATCHED)))).isEqualTo(MatchConfidence.MATCHED);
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
