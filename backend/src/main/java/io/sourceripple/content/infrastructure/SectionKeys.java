package io.sourceripple.content.infrastructure;

import io.sourceripple.content.domain.TextNormalizer;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

final class SectionKeys {

    private static final int MAX_KEY_LENGTH = 500;

    private final Map<String, Integer> counts = new HashMap<>();
    private final Set<String> assigned = new HashSet<>();

    String assign(String raw) {
        String candidate;
        do {
            int count = counts.merge(raw, 1, Integer::sum);
            candidate = count == 1 ? raw : raw + "-" + count;
            if (candidate.length() > MAX_KEY_LENGTH) {
                candidate = "key-" + TextNormalizer.sha256(candidate);
            }
        } while (!assigned.add(candidate));
        return candidate;
    }
}
