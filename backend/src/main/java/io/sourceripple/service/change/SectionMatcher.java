package io.sourceripple.service.change;

import io.sourceripple.entity.enums.MatchState;
import io.sourceripple.service.content.NormalizedSection;
import io.sourceripple.service.content.TextNormalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

final class SectionMatcher {

    private static final int MAX_FUZZY_TITLE_LENGTH = 256;
    private static final int MAX_FINGERPRINT_WORDS = 1024;
    private static final long MAX_FUZZY_PAIRS = 10_000;
    private static final Pattern WORD = Pattern.compile("[\\p{L}\\p{N}_]+");

    List<Match> match(List<NormalizedSection> before, List<NormalizedSection> after) {
        Map<String, NormalizedSection> remaining = new LinkedHashMap<>();
        after.forEach(section -> remaining.put(section.key(), section));
        Map<String, NormalizedSection> exact = new HashMap<>();

        for (NormalizedSection section : before) {
            NormalizedSection other = remaining.remove(section.key());
            if (other != null) {
                exact.put(section.key(), other);
            }
        }

        Map<String, Fingerprint> candidates = new LinkedHashMap<>();
        if ((long) (before.size() - exact.size()) * remaining.size() <= MAX_FUZZY_PAIRS) {
            remaining.forEach((key, section) -> candidates.put(key, Fingerprint.of(section)));
        }

        List<Match> matches = new ArrayList<>();

        for (NormalizedSection section : before) {
            NormalizedSection other = exact.get(section.key());
            if (other != null) {
                matches.add(new Match(section, other, MatchState.MATCHED));
                continue;
            }

            String candidate = candidates.isEmpty() ? null : uniqueCandidate(Fingerprint.of(section), candidates);
            if (candidate == null) {
                matches.add(new Match(section, null, MatchState.MISSING));
            } else {
                matches.add(new Match(section, remaining.remove(candidate), MatchState.UNCERTAIN));
                candidates.remove(candidate);
            }
        }

        remaining.values().forEach(section -> matches.add(new Match(null, section, MatchState.MATCHED)));
        return matches;
    }

    private static String uniqueCandidate(Fingerprint old, Map<String, Fingerprint> candidates) {
        if (old.title().isEmpty() || old.words().isEmpty()) {
            return null;
        }

        String selected = null;

        for (var entry : candidates.entrySet()) {
            Fingerprint other = entry.getValue();
            if (headingsMatch(old.title(), other.title()) && sameContent(old.words(), other.words())) {
                if (selected != null) {
                    return null;
                }

                selected = entry.getKey();
            }
        }

        return selected;
    }

    private static boolean headingsMatch(String old, String other) {
        int longest = Math.max(old.length(), other.length());
        int maximumEdits = longest / 5;
        if (other.isEmpty() || longest > MAX_FUZZY_TITLE_LENGTH
                || Math.abs(old.length() - other.length()) > maximumEdits) {
            return false;
        }
        if (old.equals(other)) {
            return true;
        }

        int[] previous = new int[other.length() + 1];
        int[] current = new int[other.length() + 1];

        for (int j = 0; j < previous.length; j++) {
            previous[j] = j;
        }

        for (int i = 1; i <= old.length(); i++) {
            current[0] = i;

            for (int j = 1; j <= other.length(); j++) {
                int substitute = previous[j - 1] + (old.charAt(i - 1) == other.charAt(j - 1) ? 0 : 1);
                current[j] = Math.min(substitute, Math.min(previous[j], current[j - 1]) + 1);
            }

            int[] swap = previous;
            previous = current;
            current = swap;
        }

        return previous[other.length()] <= maximumEdits;
    }

    private static boolean sameContent(Set<String> old, Set<String> other) {
        long common = old.stream().filter(other::contains).count();
        long total = old.size() + other.size() - common;
        return total > 0 && common * 100 >= total * 65;
    }

    private record Fingerprint(String title, Set<String> words) {

        static Fingerprint of(NormalizedSection section) {
            String heading = TextNormalizer.normalize(section.title()).toLowerCase(Locale.ROOT);
            Set<String> words = new HashSet<>();
            var tokens = WORD.matcher(section.text());

            for (int i = 0; i < MAX_FINGERPRINT_WORDS && tokens.find(); i++) {
                words.add(tokens.group().toLowerCase(Locale.ROOT));
            }

            return new Fingerprint(heading, words);
        }
    }

    record Match(NormalizedSection before, NormalizedSection after, MatchState state) {}
}
