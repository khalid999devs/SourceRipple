package io.sourceripple.shared.infrastructure.logging;

import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;
import tools.jackson.databind.node.StringNode;

final class LogRedactor {

    private static final String MASK = "[REDACTED]";
    private static final Set<String> SENSITIVE = Set.of(
            "authorization", "cookie", "set-cookie", "x-sr-signature", "x-sr-tick-token", "password", "secret");
    private static final Pattern LABEL = Pattern.compile(
            "(?i)(?<![\\w-])[\"']?(?:" + String.join("|", SENSITIVE) + ")[\"']?[ \\t]*[:=][ \\t]*");
    private static final JsonMapper JSON = JsonMapper.builder().build();

    private LogRedactor() {}

    static String text(String value) {
        var labels = LABEL.matcher(value);
        if (!labels.find()) {
            return value;
        }

        StringBuilder masked = new StringBuilder(value.length());
        int cursor = 0;
        do {
            int start = labels.end();
            if (start < value.length() && (value.charAt(start) == '"' || value.charAt(start) == '\'')) {
                char quote = value.charAt(start++);
                masked.append(value, cursor, start).append(MASK);
                cursor = closingQuote(value, start, quote);
            } else {
                masked.append(value, cursor, start).append(MASK);
                cursor = unquotedEnd(value, start);
            }
        } while (cursor < value.length() && labels.find(cursor));
        return masked.append(value, cursor, value.length()).toString();
    }

    static String structured(String line) {
        try {
            JsonNode event = JSON.readTree(line);
            if (event == null || !event.isObject()) {
                return omittedEvent();
            }
            return JSON.writeValueAsString(redact(event)) + "\n";
        } catch (RuntimeException ignored) {
            return omittedEvent();
        }
    }

    private static JsonNode redact(JsonNode node) {
        if (node instanceof ObjectNode object) {
            for (var entry : object.properties()) {
                String key = entry.getKey().toLowerCase(Locale.ROOT);
                String field = key.substring(key.lastIndexOf('.') + 1);
                entry.setValue(SENSITIVE.contains(field) ? StringNode.valueOf(MASK) : redact(entry.getValue()));
            }
        } else if (node instanceof ArrayNode array) {
            for (int i = 0; i < array.size(); i++) {
                array.set(i, redact(array.get(i)));
            }
        } else if (node.isString()) {
            return StringNode.valueOf(text(node.asString()));
        }
        return node;
    }

    private static int closingQuote(String value, int from, char quote) {
        for (int i = from; i < value.length(); i++) {
            char current = value.charAt(i);
            if (current == quote) {
                return i;
            }
            if (current == '\\') {
                i++;
            }
        }
        return value.length();
    }

    private static int unquotedEnd(String value, int from) {
        int cursor = from;
        while (cursor < value.length()) {
            if (value.charAt(cursor) != '\r' && value.charAt(cursor) != '\n') {
                cursor++;
                continue;
            }
            int next = cursor + 1;
            if (value.charAt(cursor) == '\r' && next < value.length() && value.charAt(next) == '\n') {
                next++;
            }
            if (next == value.length() || (value.charAt(next) != ' ' && value.charAt(next) != '\t')) {
                break;
            }
            cursor = next;
        }
        return cursor;
    }

    private static String omittedEvent() {
        return "{\"message\":\"Log event omitted because redaction failed\"}\n";
    }
}
