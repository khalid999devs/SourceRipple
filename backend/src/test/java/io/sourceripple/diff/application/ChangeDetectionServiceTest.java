package io.sourceripple.diff.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import io.sourceripple.content.domain.NormalizedDocument;
import io.sourceripple.content.domain.NormalizedSection;
import io.sourceripple.content.domain.SourceKind;
import io.sourceripple.diff.application.ChangeDetectionService.Outcome;
import io.sourceripple.diff.application.sections.SectionDiffService;
import io.sourceripple.diff.domain.model.SourceVersion;
import io.sourceripple.diff.domain.repository.ChangeEventRepository;
import io.sourceripple.diff.domain.repository.ChangeEventSectionRepository;
import io.sourceripple.diff.domain.repository.SourceSectionRepository;
import io.sourceripple.diff.domain.repository.SourceVersionRepository;
import io.sourceripple.source.domain.model.Source;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ChangeDetectionServiceTest {

    private final SourceVersionRepository versions = mock(SourceVersionRepository.class);
    private final SourceSectionRepository sections = mock(SourceSectionRepository.class);
    private final ChangeEventRepository events = mock(ChangeEventRepository.class);
    private final ChangeEventSectionRepository evidence = mock(ChangeEventSectionRepository.class);
    private final ChangeDetectionService changes =
            new ChangeDetectionService(versions, sections, events, evidence, new SectionDiffService());

    @Test
    void firstCheckStoresTheBaselineAndItsSections() {
        Source source = source();
        when(versions.save(any(SourceVersion.class))).thenAnswer(call -> call.getArgument(0));

        var result = changes.record(source, document(), Instant.EPOCH, 64, 200);
        assertThat(result.outcome()).isEqualTo(Outcome.BASELINE);
        assertThat(result.changeEventId()).isNull();
        verify(versions).save(any(SourceVersion.class));
        verify(sections).saveAll(any());
        verifyNoInteractions(events, evidence);
    }

    @Test
    void sameHashCreatesNoVersionOrSections() {
        Source source = source();
        NormalizedDocument document = document();
        SourceVersion latest = new SourceVersion(source, Instant.EPOCH, "Docs", document.contentSha256(), "body", 64, 200);
        when(versions.findFirstBySourceIdOrderByFetchedAtDescIdDesc(source.getId())).thenReturn(Optional.of(latest));

        var result = changes.record(source, document, Instant.EPOCH.plusSeconds(1), 64, 200);
        assertThat(result.outcome()).isEqualTo(Outcome.UNCHANGED);
        assertThat(result.storedVersion()).isFalse();
        verify(versions, never()).save(any());
        verifyNoInteractions(sections, events, evidence);
    }

    private Source source() {
        Source source = mock(Source.class);
        when(source.getId()).thenReturn(UUID.randomUUID());
        return source;
    }

    private NormalizedDocument document() {
        return NormalizedDocument.of(SourceKind.HTML, "Docs", List.of(NormalizedSection.of("body", "Body", "Text")));
    }
}
