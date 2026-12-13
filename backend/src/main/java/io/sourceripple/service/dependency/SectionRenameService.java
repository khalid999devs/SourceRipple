package io.sourceripple.service.dependency;

import io.sourceripple.entity.Dependency;
import io.sourceripple.entity.Watch;
import io.sourceripple.entity.enums.WatchMode;
import io.sourceripple.repository.DependencyRepository;
import io.sourceripple.repository.WatchRepository;
import io.sourceripple.service.change.SectionDiffService.ChangedSection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

// When a section is found under a new key because its heading or anchor was renamed, the dependencies and
// section watches on the old key move to the new one. The uncertain impact raised for the rename asks a person to
// check the match, and later edits to the section keep raising impacts.
@Service
public class SectionRenameService {

    private final DependencyRepository dependencies;
    private final WatchRepository watches;

    public SectionRenameService(DependencyRepository dependencies, WatchRepository watches) {
        this.dependencies = dependencies;
        this.watches = watches;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void follow(UUID sourceId, List<ChangedSection> changes) {
        Map<String, String> renames = new HashMap<>();
        changes.stream()
                .filter(change -> change.previousKey() != null)
                .forEach(change -> renames.put(change.previousKey(), change.key()));

        if (renames.isEmpty()) {
            return;
        }

        for (Dependency dependency : dependencies.findBySourceIdAndSectionKeyIn(sourceId, renames.keySet())) {
            String next = renames.get(dependency.getSectionKey());
            // The same object may already depend on the new key, and two dependencies cannot share one.
            boolean taken = dependencies.duplicate(
                    dependency.getWatch().getId(), next, dependency.getExternalId(), dependency.getId());
            if (!taken) {
                dependency.followSection(next);
            }
        }

        watches.findBySourceIdAndMode(sourceId, WatchMode.SECTIONS).forEach(watch -> watch.followSections(renames));
    }
}
