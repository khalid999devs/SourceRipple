package io.sourceripple.diff.application;

import io.sourceripple.diff.domain.repository.SourceSectionRepository;
import io.sourceripple.diff.domain.repository.SourceVersionRepository;
import io.sourceripple.diff.domain.repository.SourceVersionRepository.VersionSummary;
import io.sourceripple.shared.api.PageResponse;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class VersionQueryService {

    private final SourceVersionRepository versions;
    private final SourceSectionRepository sections;

    public VersionQueryService(SourceVersionRepository versions, SourceSectionRepository sections) {
        this.versions = versions;
        this.sections = sections;
    }

    public PageResponse<Version> list(UUID sourceId, int page, int size) {
        return PageResponse.from(
                versions.summarizeBySourceId(sourceId, PageResponse.request(page, size, Sort.unsorted())),
                Version::from);
    }

    public List<Section> latestSections(UUID sourceId) {
        return versions.findLatestId(sourceId)
                .map(sections::findByVersionIdOrderByPosition)
                .orElseGet(List::of)
                .stream()
                .map(section -> new Section(section.getStableKey(), section.getTitle(), section.getBodyText()))
                .toList();
    }

    public boolean hasLatestSection(UUID sourceId, String key) {
        return versions.findLatestId(sourceId).filter(id -> sections.existsByVersionIdAndStableKey(id, key)).isPresent();
    }

    public record Version(
            UUID versionId, Instant fetchedAt, String title, String contentSha256, long byteCount, int httpStatus) {

        private static Version from(VersionSummary value) {
            return new Version(value.getVersionId(), value.getFetchedAt(), value.getTitle(), value.getContentSha256(),
                    value.getByteCount(), value.getHttpStatus());
        }
    }

    public record Section(String key, String title, String text) {}
}
