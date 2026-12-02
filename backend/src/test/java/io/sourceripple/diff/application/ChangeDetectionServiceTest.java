package io.sourceripple.diff.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import io.sourceripple.content.domain.NormalizedDocument;
import io.sourceripple.content.domain.NormalizedSection;
import io.sourceripple.content.domain.SourceKind;
import io.sourceripple.diff.application.ChangeDetectionService.Result;
import io.sourceripple.diff.domain.model.SourceVersion;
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
    private final ChangeDetectionService changes = new ChangeDetectionService(versions, sections);

    @Test
    void firstCheckStoresTheBaselineAndItsSections() {
        Source source = source();
        when(versions.save(any(SourceVersion.class))).thenAnswer(call -> call.getArgument(0));

        assertThat(changes.record(source, document(), Instant.EPOCH, 64, 200)).isEqualTo(Result.BASELINE);
        verify(versions).save(any(SourceVersion.class));
        verify(sections).saveAll(any());
    }

    @Test
    void sameHashCreatesNoVersionOrSections() {
        Source source = source();
        NormalizedDocument document = document();
        SourceVersion latest = new SourceVersion(source, Instant.EPOCH, "Docs", document.contentSha256(), "body", 64, 200);
        when(versions.findFirstBySourceIdOrderByFetchedAtDescIdDesc(source.getId())).thenReturn(Optional.of(latest));

        assertThat(changes.record(source, document, Instant.EPOCH.plusSeconds(1), 64, 200)).isEqualTo(Result.UNCHANGED);
        verify(versions, org.mockito.Mockito.never()).save(any());
        verifyNoInteractions(sections);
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
