package io.sourceripple.diff.application;

import io.sourceripple.content.domain.NormalizedDocument;
import io.sourceripple.content.domain.NormalizedSection;
import io.sourceripple.diff.domain.model.SourceSection;
import io.sourceripple.diff.domain.model.SourceVersion;
import io.sourceripple.diff.domain.repository.SourceSectionRepository;
import io.sourceripple.diff.domain.repository.SourceVersionRepository;
import io.sourceripple.source.domain.model.Source;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ChangeDetectionService {

    private final SourceVersionRepository versions;
    private final SourceSectionRepository sections;

    public ChangeDetectionService(SourceVersionRepository versions, SourceSectionRepository sections) {
        this.versions = versions;
        this.sections = sections;
    }

    public boolean hasVersion(UUID sourceId) {
        return versions.existsBySourceId(sourceId);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public Result record(Source source, NormalizedDocument document, Instant fetchedAt, long bytes, int httpStatus) {
        SourceVersion latest = versions.findFirstBySourceIdOrderByFetchedAtDescIdDesc(source.getId()).orElse(null);
        if (latest != null && latest.getContentSha256().equals(document.contentSha256())) {
            return Result.UNCHANGED;
        }
        String normalizedText = document.sections().stream().map(NormalizedSection::text).collect(Collectors.joining("\n"));
        SourceVersion saved = versions.save(new SourceVersion(source, fetchedAt, document.title(),
                document.contentSha256(), normalizedText, bytes, httpStatus));
        List<NormalizedSection> values = document.sections();
        sections.saveAll(IntStream.range(0, values.size()).mapToObj(position -> {
            NormalizedSection value = values.get(position);
            return new SourceSection(saved, position, value.key(), value.title(), value.text(), value.sha256());
        }).toList());

        return latest == null ? Result.BASELINE : Result.CHANGED;
    }

    public enum Result {
        BASELINE,
        UNCHANGED,
        CHANGED
    }
}
