package io.sourceripple.service.change;

import io.sourceripple.entity.ChangeEventSection.DiffOp;
import io.sourceripple.entity.enums.ChangeType;
import io.sourceripple.entity.enums.MatchState;
import io.sourceripple.entity.enums.SourceKind;
import io.sourceripple.service.content.NormalizedSection;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.springframework.stereotype.Service;

@Service
public class SectionDiffService {

    private final SectionMatcher matcher = new SectionMatcher();
    private final WordDiffer words = new WordDiffer();

    public List<ChangedSection> compare(List<NormalizedSection> before, List<NormalizedSection> after) {
        return compare(SourceKind.HTML, before, after);
    }

    public List<ChangedSection> compare(SourceKind kind, List<NormalizedSection> before, List<NormalizedSection> after) {
        List<SectionMatcher.Match> matches = matcher.match(before, after);
        Set<String> agedOut = kind == SourceKind.RSS ? agedOut(before, after, matches) : Set.of();

        return matches.stream()
                .filter(match -> match.after() != null || !agedOut.contains(match.before().key()))
                .map(this::changed)
                .filter(Objects::nonNull)
                .toList();
    }

    // A feed holds only its latest entries, so a new entry pushes the oldest off the far end. Entries that left
    // from that end while new ones arrived at the other are ageing, not removals. An entry that leaves from the
    // middle, or leaves when nothing new arrived, was withdrawn and is still reported.
    private static Set<String> agedOut(
            List<NormalizedSection> before, List<NormalizedSection> after, List<SectionMatcher.Match> matches) {
        Set<String> added = new HashSet<>();
        Set<String> missing = new HashSet<>();

        for (SectionMatcher.Match match : matches) {
            if (match.before() == null) {
                added.add(match.after().key());
            } else if (match.after() == null) {
                missing.add(match.before().key());
            }
        }

        if (added.isEmpty() || missing.isEmpty()) {
            return Set.of();
        }

        Set<String> agedOut = new HashSet<>();

        // Newest first: the new entries are on top and the oldest fall off the bottom.
        if (added.contains(after.getFirst().key())) {
            for (int i = before.size() - 1; i >= 0 && missing.contains(before.get(i).key()); i--) {
                agedOut.add(before.get(i).key());
            }
        }

        // Oldest first: the new entries are at the bottom and the oldest fall off the top.
        if (added.contains(after.getLast().key())) {
            for (int i = 0; i < before.size() && missing.contains(before.get(i).key()); i++) {
                agedOut.add(before.get(i).key());
            }
        }

        return agedOut;
    }

    private ChangedSection changed(SectionMatcher.Match match) {
        NormalizedSection before = match.before();
        NormalizedSection after = match.after();
        if (before == null) {
            return changed(after.key(), after.title(), ChangeType.ADDED, match.state(), null, bodyOrTitle(after));
        }
        if (after == null) {
            return changed(before.key(), before.title(), ChangeType.REMOVED, match.state(), bodyOrTitle(before), null);
        }
        if (match.state() == MatchState.MATCHED && before.sha256().equals(after.sha256())) {
            return null;
        }

        boolean titleChanged = !before.title().equals(after.title());
        String oldText = titleChanged ? withHeading(before) : bodyOrTitle(before);
        String newText = titleChanged ? withHeading(after) : bodyOrTitle(after);
        return changed(before.key(), after.title(), ChangeType.MODIFIED, match.state(), oldText, newText);
    }

    private ChangedSection changed(String key, String title, ChangeType type, MatchState state, String old, String next) {
        return new ChangedSection(key, title, type, state, old, next, words.diff(old, next));
    }

    private static String withHeading(NormalizedSection section) {
        return section.text().isBlank() ? section.title() : section.title() + "\n" + section.text();
    }

    private static String bodyOrTitle(NormalizedSection section) {
        return section.text().isBlank() ? section.title() : section.text();
    }

    public record ChangedSection(
            String key, String title, ChangeType type, MatchState state, String oldText, String newText, List<DiffOp> ops) {}
}
