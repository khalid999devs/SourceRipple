package io.sourceripple.service.change;

import io.sourceripple.entity.ChangeEventSection.DiffOp;
import io.sourceripple.entity.enums.ChangeType;
import io.sourceripple.entity.enums.MatchState;
import io.sourceripple.service.content.NormalizedSection;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Service;

@Service
public class SectionDiffService {

    private final SectionMatcher matcher = new SectionMatcher();
    private final WordDiffer words = new WordDiffer();

    public List<ChangedSection> compare(List<NormalizedSection> before, List<NormalizedSection> after) {
        return matcher.match(before, after).stream().map(this::changed).filter(Objects::nonNull).toList();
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

        // A section found under a new key, because its heading or anchor was renamed, is reported under the new
        // key and remembers the old one, so dependencies on the old key can be moved across.
        if (match.state() == MatchState.UNCERTAIN && !before.key().equals(after.key())) {
            return new ChangedSection(after.key(), after.title(), ChangeType.MODIFIED, match.state(), oldText, newText,
                    words.diff(oldText, newText), before.key());
        }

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

    // previousKey is set only when the section was found under a new key.
    public record ChangedSection(
            String key,
            String title,
            ChangeType type,
            MatchState state,
            String oldText,
            String newText,
            List<DiffOp> ops,
            String previousKey) {

        public ChangedSection(String key, String title, ChangeType type, MatchState state, String oldText,
                String newText, List<DiffOp> ops) {
            this(key, title, type, state, oldText, newText, ops, null);
        }
    }
}
