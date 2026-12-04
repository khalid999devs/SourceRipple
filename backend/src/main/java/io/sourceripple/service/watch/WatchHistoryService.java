package io.sourceripple.service.watch;

import io.sourceripple.dto.PageResponse;
import io.sourceripple.dto.watch.MonitorRunResponse;
import io.sourceripple.dto.watch.SectionResponse;
import io.sourceripple.dto.watch.VersionResponse;
import io.sourceripple.repository.MonitorRunRepository;
import io.sourceripple.repository.SourceSectionRepository;
import io.sourceripple.repository.SourceVersionRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class WatchHistoryService {

    private final SourceVersionRepository versions;
    private final SourceSectionRepository sections;
    private final MonitorRunRepository runs;

    public WatchHistoryService(
            SourceVersionRepository versions, SourceSectionRepository sections, MonitorRunRepository runs) {
        this.versions = versions;
        this.sections = sections;
        this.runs = runs;
    }

    public PageResponse<VersionResponse> versions(UUID sourceId, int page, int size) {
        return PageResponse.from(
                versions.summarizeBySourceId(sourceId, PageResponse.request(page, size, Sort.unsorted())),
                VersionResponse::from);
    }

    public PageResponse<MonitorRunResponse> runs(UUID sourceId, int page, int size) {
        Sort newestFirst = Sort.by("startedAt", "id").descending();

        return PageResponse.from(
                runs.findBySourceId(sourceId, PageResponse.request(page, size, newestFirst)),
                MonitorRunResponse::from);
    }

    public List<SectionResponse> latestSections(UUID sourceId) {
        return versions.findLatestId(sourceId)
                .map(sections::findByVersionIdOrderByPosition)
                .orElseGet(List::of)
                .stream()
                .map(section -> new SectionResponse(section.getStableKey(), section.getTitle(), section.getBodyText()))
                .toList();
    }

    public boolean hasLatestSection(UUID sourceId, String key) {
        return versions.findLatestId(sourceId)
                .filter(versionId -> sections.existsByVersionIdAndStableKey(versionId, key))
                .isPresent();
    }
}
