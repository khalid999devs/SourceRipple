package io.sourceripple.service.impact;

import io.sourceripple.repository.ImpactRepository;
import io.sourceripple.service.project.ProjectSummary;
import io.sourceripple.service.project.ProjectSummaryContributor;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
class ImpactSummaryContributor implements ProjectSummaryContributor {

    private final ImpactRepository impacts;

    ImpactSummaryContributor(ImpactRepository impacts) {
        this.impacts = impacts;
    }

    @Override
    public void contribute(UUID projectId, ProjectSummary summary) {
        Map<String, Long> counts = new HashMap<>();
        impacts.countByReviewStatus(projectId).forEach(count -> counts.put(count.getStatus().name(), count.getTotal()));
        summary.setImpactsByStatus(counts);
    }
}
