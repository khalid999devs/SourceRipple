package io.sourceripple.diff.application;

import io.sourceripple.diff.domain.model.ChangeEvent;
import io.sourceripple.diff.domain.model.ChangeEventSection;
import io.sourceripple.diff.domain.model.ChangeEventSection.DiffOp;
import io.sourceripple.diff.domain.model.ChangeType;
import io.sourceripple.diff.domain.model.MatchState;
import io.sourceripple.diff.domain.repository.ChangeEventRepository;
import io.sourceripple.diff.domain.repository.ChangeEventSectionRepository;
import io.sourceripple.identity.application.access.AccessPolicy;
import io.sourceripple.shared.api.PageResponse;
import io.sourceripple.shared.api.error.status.NotFoundException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ChangeQueryService {

    private final ChangeEventRepository changes;
    private final ChangeEventSectionRepository sections;
    private final AccessPolicy access;

    public ChangeQueryService(ChangeEventRepository changes, ChangeEventSectionRepository sections, AccessPolicy access) {
        this.changes = changes;
        this.sections = sections;
        this.access = access;
    }

    public PageResponse<Summary> list(UUID projectId, int page, int size) {
        access.requireProjectMember(projectId);
        return PageResponse.from(changes.findProjectChanges(projectId,
                PageResponse.request(page, size, Sort.by("occurredAt", "id").descending())), Summary::from);
    }

    public Detail get(UUID changeId) {
        access.requireChangeMember(changeId);
        ChangeEvent change = changes.findById(changeId)
                .orElseThrow(() -> new NotFoundException("The change was not found."));
        return new Detail(Summary.from(change),
                sections.findByChangeEventIdOrderBySectionKeyAsc(changeId).stream().map(Evidence::from).toList());
    }

    public Map<UUID, List<Excerpt>> excerpts(Collection<UUID> changeIds) {
        if (changeIds.isEmpty()) {
            return Map.of();
        }
        Map<UUID, List<Excerpt>> excerpts = new LinkedHashMap<>();
        for (var row : sections.excerpts(changeIds)) {
            excerpts.computeIfAbsent(row.getChangeId(), ignored -> new ArrayList<>())
                    .add(new Excerpt(row.getSectionKey(), row.getTitle(), row.getOldText(), row.getNewText()));
        }
        return excerpts;
    }

    public record Summary(
            UUID changeId, UUID sourceId, String canonicalUrl, UUID fromVersionId, UUID toVersionId,
            int sectionsChanged, Instant occurredAt) {

        static Summary from(ChangeEvent change) {
            return new Summary(change.getId(), change.getSource().getId(), change.getSource().getCanonicalUrl(),
                    change.getFromVersion() == null ? null : change.getFromVersion().getId(),
                    change.getToVersion() == null ? null : change.getToVersion().getId(),
                    change.getSectionsChanged(), change.getOccurredAt());
        }
    }

    public record Detail(Summary change, List<Evidence> sections) {}

    public record Evidence(String key, String title, ChangeType type, MatchState matchState,
                           String oldText, String newText, List<DiffOp> diffOps) {

        static Evidence from(ChangeEventSection section) {
            return new Evidence(section.getSectionKey(), section.getTitle(), section.getChangeType(),
                    section.getMatchState(), section.getOldText(), section.getNewText(), section.getDiffOps());
        }
    }

    public record Excerpt(String key, String title, String oldText, String newText) {}
}
