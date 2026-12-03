package io.sourceripple.diff.application.sections;

import com.github.difflib.DiffUtils;
import io.sourceripple.diff.domain.model.ChangeEventSection.DiffOp;
import io.sourceripple.diff.domain.model.ChangeEventSection.Operation;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

final class WordDiffer {

    private static final Pattern TOKEN = Pattern.compile("\\S+|\\s+");
    private static final int MAX_TOKENS = 6000;

    List<DiffOp> diff(String oldText, String newText) {
        String oldValue = Objects.requireNonNullElse(oldText, "");
        String newValue = Objects.requireNonNullElse(newText, "");
        if (oldValue.equals(newValue)) {
            return oldValue.isEmpty() ? List.of() : List.of(new DiffOp(Operation.EQUAL, oldValue));
        }
        if (oldValue.isEmpty()) {
            return List.of(new DiffOp(Operation.INSERT, newValue));
        }
        if (newValue.isEmpty()) {
            return List.of(new DiffOp(Operation.DELETE, oldValue));
        }

        List<String> before = tokenize(oldValue);
        List<String> after = tokenize(newValue);
        if (before == null || after == null || before.size() + after.size() > MAX_TOKENS) {
            return List.of(new DiffOp(Operation.DELETE, oldValue), new DiffOp(Operation.INSERT, newValue));
        }
        List<DiffOp> operations = new ArrayList<>();
        int position = 0;
        for (var delta : DiffUtils.diff(before, after).getDeltas()) {
            int changedAt = delta.getSource().getPosition();
            add(operations, Operation.EQUAL, before.subList(position, changedAt));
            add(operations, Operation.DELETE, delta.getSource().getLines());
            add(operations, Operation.INSERT, delta.getTarget().getLines());
            position = changedAt + delta.getSource().size();
        }
        add(operations, Operation.EQUAL, before.subList(position, before.size()));
        return List.copyOf(operations);
    }

    private static List<String> tokenize(String text) {
        var matcher = TOKEN.matcher(text);
        List<String> tokens = new ArrayList<>();
        while (matcher.find()) {
            if (tokens.size() == MAX_TOKENS) {
                return null;
            }
            tokens.add(matcher.group());
        }
        return tokens;
    }

    private static void add(List<DiffOp> operations, Operation type, List<String> tokens) {
        if (!tokens.isEmpty()) {
            operations.add(new DiffOp(type, String.join("", tokens)));
        }
    }
}
