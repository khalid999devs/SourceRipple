package io.sourceripple.diff.application;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import io.sourceripple.content.domain.NormalizedDocument;
import io.sourceripple.content.domain.NormalizedSection;
import io.sourceripple.content.domain.TextNormalizer;
import io.sourceripple.diff.application.sections.SectionDiffService;
import io.sourceripple.diff.application.sections.SectionDiffService.ChangedSection;
import io.sourceripple.diff.domain.model.ChangeEvent;
import io.sourceripple.diff.domain.model.ChangeEventSection;
import io.sourceripple.diff.domain.model.SourceSection;
import io.sourceripple.diff.domain.model.SourceVersion;
import io.sourceripple.diff.domain.repository.SourceSectionRepository;
import io.sourceripple.diff.domain.repository.SourceVersionRepository;
import io.sourceripple.diff.domain.repository.ChangeEventRepository;
import io.sourceripple.diff.domain.repository.ChangeEventSectionRepository;
import io.sourceripple.shared.infrastructure.SourceRippleMetrics;
import io.sourceripple.source.domain.model.Source;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ChangeDetectionService {

    private final SourceVersionRepository versions;
    private final SourceSectionRepository sections;
    private final ChangeEventRepository events;
    private final ChangeEventSectionRepository evidence;
    private final SectionDiffService diffs;
    private final SourceRippleMetrics metrics;

    public ChangeDetectionService(SourceVersionRepository versions, SourceSectionRepository sections,
            ChangeEventRepository events, ChangeEventSectionRepository evidence, SectionDiffService diffs) {
        this(versions, sections, events, evidence, diffs, new SourceRippleMetrics(new SimpleMeterRegistry()));
    }

    @Autowired
    public ChangeDetectionService(SourceVersionRepository versions, SourceSectionRepository sections,
            ChangeEventRepository events, ChangeEventSectionRepository evidence, SectionDiffService diffs,
            SourceRippleMetrics metrics) {
        this.versions = versions;
        this.sections = sections;
        this.events = events;
        this.evidence = evidence;
        this.diffs = diffs;
        this.metrics = metrics;
    }

    public boolean hasVersion(UUID sourceId) {
        return versions.existsBySourceId(sourceId);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public Result record(Source source, NormalizedDocument document, Instant fetchedAt, long bytes, int httpStatus) {
        SourceVersion latest = versions.findFirstBySourceIdOrderByFetchedAtDescIdDesc(source.getId()).orElse(null);
        if (latest != null && latest.getContentSha256().equals(document.contentSha256())) {
            return new Result(Outcome.UNCHANGED, null, false);
        }
        String normalizedText = document.sections().stream().map(NormalizedSection::text).collect(Collectors.joining("\n"));
        SourceVersion saved = versions.save(new SourceVersion(source, fetchedAt, document.title(),
                document.contentSha256(), normalizedText, bytes, httpStatus));
        List<NormalizedSection> values = document.sections();
        sections.saveAll(IntStream.range(0, values.size()).mapToObj(position -> {
            NormalizedSection value = values.get(position);
            return new SourceSection(saved, position, value.key(), value.title(), value.text(), value.sha256());
        }).toList());

        if (latest == null) {
            return new Result(Outcome.BASELINE, null, true);
        }
        return recordChange(source, latest, saved, values, fetchedAt);
    }

    private Result recordChange(Source source, SourceVersion before, SourceVersion after,
            List<NormalizedSection> nextSections, Instant fetchedAt) {
        List<NormalizedSection> previous = sections.findByVersionIdOrderByPosition(before.getId()).stream()
                .map(section -> new NormalizedSection(
                        section.getStableKey(), section.getTitle(), section.getBodyText(), section.getSectionSha256()))
                .toList();
        List<ChangedSection> changes = diffs.compare(previous, nextSections);
        if (changes.isEmpty()) {
            return new Result(Outcome.UNCHANGED, null, true);
        }

        String fingerprint = TextNormalizer.sha256(
                source.getId() + "|" + before.getContentSha256() + "|" + after.getContentSha256());
        if (events.existsByFingerprint(fingerprint)) {
            return new Result(Outcome.CHANGED, null, true);
        }
        ChangeEvent event = events.save(new ChangeEvent(source, before, after, fingerprint, changes.size(), fetchedAt));
        evidence.saveAll(changes.stream().map(change -> new ChangeEventSection(event, change.key(), change.title(),
                change.type(), change.state(), change.oldText(), change.newText(), change.ops())).toList());
        metrics.recordChangesDetected(1);
        return new Result(Outcome.CHANGED, event.getId(), true, changes);
    }

    public void prune(UUID sourceId, int retained) {
        versions.pruneOlderVersions(sourceId, retained);
    }

    public record Result(Outcome outcome, UUID changeEventId, boolean storedVersion, List<ChangedSection> changedSections) {

        public Result(Outcome outcome, UUID changeEventId, boolean storedVersion) {
            this(outcome, changeEventId, storedVersion, List.of());
        }
    }

    public enum Outcome {
        BASELINE,
        UNCHANGED,
        CHANGED
    }
}
