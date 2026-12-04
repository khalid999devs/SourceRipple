package io.sourceripple.impact.application.triage;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import io.sourceripple.diff.application.sections.SectionDiffService.ChangedSection;
import io.sourceripple.diff.domain.model.ChangeEvent;
import io.sourceripple.diff.domain.model.ChangeType;
import io.sourceripple.diff.domain.model.MatchState;
import io.sourceripple.impact.domain.model.Dependency;
import io.sourceripple.impact.domain.model.Impact;
import io.sourceripple.impact.domain.model.MatchConfidence;
import io.sourceripple.impact.domain.repository.DependencyRepository;
import io.sourceripple.impact.domain.repository.ImpactRepository;
import io.sourceripple.shared.infrastructure.SourceRippleMetrics;
import jakarta.persistence.EntityManager;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ImpactService {

    private final DependencyRepository dependencies;
    private final ImpactRepository impacts;
    private final EntityManager entities;
    private final Clock clock;
    private final SourceRippleMetrics metrics;

    public ImpactService(DependencyRepository dependencies, ImpactRepository impacts, EntityManager entities, Clock clock) {
        this(dependencies, impacts, entities, clock, new SourceRippleMetrics(new SimpleMeterRegistry()));
    }

    @Autowired
    public ImpactService(DependencyRepository dependencies, ImpactRepository impacts, EntityManager entities, Clock clock,
            SourceRippleMetrics metrics) {
        this.dependencies = dependencies;
        this.impacts = impacts;
        this.entities = entities;
        this.clock = clock;
        this.metrics = metrics;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public List<Impact> createImpacts(UUID eventId, UUID sourceId, List<ChangedSection> changes) {
        if (changes.isEmpty()) {
            return List.of();
        }
        Map<String, ChangedSection> bySection = new HashMap<>();
        changes.forEach(change -> bySection.put(change.key(), change));
        ChangeEvent event = entities.getReference(ChangeEvent.class, eventId);
        Instant now = clock.instant();
        List<Impact> matched = new ArrayList<>();
        for (Dependency dependency : dependencies.findActiveTargets(sourceId)) {
            MatchConfidence confidence = classify(dependency.getSectionKey(), bySection);
            if (confidence != null) {
                matched.add(new Impact(event, dependency, dependency.getWatch().getProject(), confidence, now));
            }
        }
        List<Impact> saved = impacts.saveAll(matched);
        saved.forEach(impact -> metrics.recordImpactCreated(impact.getMatchConfidence().name()));
        return saved;
    }

    static MatchConfidence classify(String key, Map<String, ChangedSection> bySection) {
        if (key == null) {
            return bySection.isEmpty() ? null : MatchConfidence.MATCHED;
        }
        ChangedSection section = bySection.get(key);
        if (section == null) {
            return null;
        }
        if (section.state() == MatchState.UNCERTAIN || section.state() == MatchState.MISSING) {
            return MatchConfidence.UNCERTAIN;
        }
        return section.type() == ChangeType.ADDED ? null : MatchConfidence.MATCHED;
    }
}
