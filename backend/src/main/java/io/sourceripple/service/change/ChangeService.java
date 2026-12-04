package io.sourceripple.service.change;

import io.sourceripple.dto.PageResponse;
import io.sourceripple.dto.change.ChangeResponse;
import io.sourceripple.dto.change.ChangeSectionResponse;
import io.sourceripple.dto.change.ChangeSummaryResponse;
import io.sourceripple.dto.impact.ImpactResponse;
import io.sourceripple.entity.ChangeEvent;
import io.sourceripple.exception.NotFoundException;
import io.sourceripple.repository.ChangeEventRepository;
import io.sourceripple.repository.ChangeEventSectionRepository;
import io.sourceripple.security.AccessPolicy;
import io.sourceripple.service.impact.ImpactService;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ChangeService {

    private final ChangeEventRepository changes;
    private final ChangeEventSectionRepository sections;
    private final ImpactService impacts;
    private final AccessPolicy access;

    public ChangeService(
            ChangeEventRepository changes,
            ChangeEventSectionRepository sections,
            ImpactService impacts,
            AccessPolicy access) {
        this.changes = changes;
        this.sections = sections;
        this.impacts = impacts;
        this.access = access;
    }

    public PageResponse<ChangeSummaryResponse> list(UUID projectId, int page, int size) {
        access.requireProjectMember(projectId);

        Sort newestFirst = Sort.by("occurredAt", "id").descending();
        return PageResponse.from(
                changes.findProjectChanges(projectId, PageResponse.request(page, size, newestFirst)),
                ChangeSummaryResponse::from);
    }

    public ChangeResponse get(UUID changeId) {
        access.requireChangeMember(changeId);

        ChangeEvent change = changes.findById(changeId)
                .orElseThrow(() -> new NotFoundException("The change was not found."));

        List<ChangeSectionResponse> changedSections = sections.findByChangeEventIdOrderBySectionKeyAsc(changeId)
                .stream()
                .map(ChangeSectionResponse::from)
                .toList();
        List<ImpactResponse> affected = impacts.forChange(changeId);

        return new ChangeResponse(ChangeSummaryResponse.from(change), changedSections, affected);
    }
}
