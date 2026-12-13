package io.sourceripple.service.content;

import io.sourceripple.entity.enums.SourceKind;
import io.sourceripple.exception.UnsupportedContentException;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import org.snakeyaml.engine.v2.api.LoadSettings;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.dataformat.yaml.YAMLFactory;
import tools.jackson.dataformat.yaml.YAMLMapper;

// Reads an OpenAPI 3 document in JSON or YAML. Each operation becomes one section keyed like "POST /v1/charges",
// with its parameters, request body and responses written out as indented text. Object keys are sorted and text is
// collapsed to single spaces, so reordering or reformatting the file is not a change. Only references inside the
// document are followed. A $ref to another file or URL is written down as it is and never fetched.
@Component
public class OpenApiAdapter implements SourceAdapter {

    // An operation that would be longer is written again with fewer nested schemas expanded.
    static final int MAX_SECTION_CHARS = 20_000;
    static final int MAX_REF_HOPS = 3;
    private static final int MAX_DEPTH = 12;
    private static final List<String> METHODS =
            List.of("get", "put", "post", "delete", "options", "head", "patch", "trace");
    private static final List<String> PARAMETER_PLACES = List.of("path", "query", "header", "cookie");
    private static final List<String> LIMITS = List.of("minimum", "maximum", "exclusiveMinimum", "exclusiveMaximum",
            "minLength", "maxLength", "pattern", "minItems", "maxItems", "uniqueItems", "default", "const");

    private final ObjectMapper json = JsonMapper.builder().build();
    private final ObjectMapper yaml = YAMLMapper.builder(YAMLFactory.builder()
                    .loadSettings(LoadSettings.builder()
                            .setCodePointLimit(Integer.MAX_VALUE)
                            .setMaxAliasesForCollections(50)
                            .build())
                    .build())
            .build();

    @Override
    public SourceKind kind() {
        return SourceKind.OPENAPI;
    }

    @Override
    public NormalizedDocument adapt(byte[] body, Charset declaredCharset, String baseUrl, ExtractionRuleSet rules) {
        JsonNode root = read(body);
        String version = text(root.path("openapi"));
        if (!version.startsWith("3.")) {
            throw new UnsupportedContentException(root.has("swagger")
                    ? "This is a Swagger 2.0 file. Only OpenAPI 3 documents can be watched."
                    : "This file is not an OpenAPI 3 document.");
        }

        List<NormalizedSection> sections = new ArrayList<>();

        for (Map.Entry<String, JsonNode> path : sorted(root.path("paths")).entrySet()) {
            JsonNode item = local(root, path.getValue());

            for (String method : METHODS) {
                JsonNode operation = item.get(method);
                if (operation != null && operation.isObject()) {
                    sections.add(section(root, path.getKey(), item, method, operation));
                }
            }
        }

        return NormalizedDocument.of(SourceKind.OPENAPI,
                TextNormalizer.normalize(text(root.path("info").path("title"))), sections);
    }

    private JsonNode read(byte[] body) {
        try {
            JsonNode root = startsLikeJson(body) ? json.readTree(body) : yaml.readTree(body);
            if (root == null || !root.isObject()) {
                throw new UnsupportedContentException("This file is not an OpenAPI 3 document.");
            }

            return root;
        } catch (JacksonException unreadable) {
            throw new UnsupportedContentException("This file could not be read as JSON or YAML.");
        }
    }

    private static boolean startsLikeJson(byte[] body) {
        boolean bom = body.length >= 3 && (body[0] & 0xFF) == 0xEF && (body[1] & 0xFF) == 0xBB && (body[2] & 0xFF) == 0xBF;

        for (int i = bom ? 3 : 0; i < body.length; i++) {
            if (!Character.isWhitespace(body[i])) {
                return body[i] == '{';
            }
        }

        return false;
    }

    private NormalizedSection section(JsonNode root, String path, JsonNode item, String method, JsonNode operation) {
        String key = method.toUpperCase(Locale.ROOT) + " " + path;
        String summary = TextNormalizer.normalize(text(operation.path("summary")));
        Writer writer;
        int hops = MAX_REF_HOPS;

        do {
            writer = new Writer(root, hops);
            operation(writer, item, operation);
        } while (writer.overflowed() && hops-- > 0);

        return NormalizedSection.of(key, summary.isEmpty() ? key : summary, writer.text());
    }

    private void operation(Writer out, JsonNode item, JsonNode operation) {
        String operationId = text(operation.path("operationId"));
        if (!operationId.isEmpty()) {
            out.line(0, "Operation ID " + operationId);
        }
        if (operation.path("deprecated").asBoolean(false)) {
            out.line(0, "Deprecated");
        }

        out.line(0, text(operation.path("description")));
        security(out, operation.has("security") ? operation.get("security") : out.root.path("security"));
        parameters(out, item.path("parameters"), operation.path("parameters"));

        if (operation.has("requestBody")) {
            JsonNode body = out.resolve(operation.get("requestBody"));
            out.line(0, "Request body" + (body.path("required").asBoolean(false) ? " (required)" : "")
                    + sentence(text(body.path("description"))));
            content(out, body.path("content"), 1);
        }

        JsonNode responses = operation.path("responses");
        if (!responses.isEmpty()) {
            out.line(0, "Responses");
        }

        for (Map.Entry<String, JsonNode> entry : sorted(responses).entrySet()) {
            JsonNode response = out.resolve(entry.getValue());
            String description = TextNormalizer.normalize(text(response.path("description")));
            out.line(1, entry.getKey() + (description.isEmpty() ? "" : ": " + description));

            for (Map.Entry<String, JsonNode> header : sorted(response.path("headers")).entrySet()) {
                JsonNode resolved = out.resolve(header.getValue());
                schema(out, "header " + header.getKey(), resolved.path("schema"),
                        text(resolved.path("description")), 2);
            }

            content(out, response.path("content"), 2);
        }
    }

    private static void security(Writer out, JsonNode requirements) {
        if (!requirements.isArray()) {
            return;
        }

        List<String> options = new ArrayList<>();

        for (JsonNode requirement : requirements) {
            List<String> schemes = new ArrayList<>();
            sorted(requirement).forEach((name, scopes) -> {
                List<String> names = new ArrayList<>();
                scopes.forEach(scope -> names.add(text(scope)));
                names.sort(null);
                schemes.add(names.isEmpty() ? name : name + " (" + String.join(", ", names) + ")");
            });
            options.add(schemes.isEmpty() ? "none" : String.join(" and ", schemes));
        }
        if (options.isEmpty()) {
            options.add("none");
        }

        out.line(0, "Security " + String.join(" or ", options));
    }

    // Parameters set on the path apply to every operation, unless the operation sets one with the same name and place.
    private void parameters(Writer out, JsonNode shared, JsonNode own) {
        Map<String, JsonNode> byPlace = new TreeMap<>(Comparator
                .comparingInt((String id) -> placeOrder(id.substring(0, id.indexOf(' '))))
                .thenComparing(id -> id));

        for (JsonNode list : List.of(shared, own)) {
            for (JsonNode reference : list) {
                JsonNode parameter = out.resolve(reference);
                byPlace.put(text(parameter.path("in")) + " " + text(parameter.path("name")), parameter);
            }
        }

        if (!byPlace.isEmpty()) {
            out.line(0, "Parameters");
        }

        for (Map.Entry<String, JsonNode> entry : byPlace.entrySet()) {
            JsonNode parameter = entry.getValue();
            String label = entry.getKey() + flags(parameter.path("required").asBoolean(false),
                    parameter.path("deprecated").asBoolean(false));
            if (parameter.has("content")) {
                out.line(1, label + sentence(text(parameter.path("description"))));
                content(out, parameter.path("content"), 2);
            } else {
                schema(out, label, parameter.path("schema"), text(parameter.path("description")), 1);
            }
        }
    }

    private static int placeOrder(String place) {
        int index = PARAMETER_PLACES.indexOf(place);
        return index < 0 ? PARAMETER_PLACES.size() : index;
    }

    private void content(Writer out, JsonNode content, int depth) {
        for (Map.Entry<String, JsonNode> media : sorted(content).entrySet()) {
            schema(out, media.getKey(), media.getValue().path("schema"), "", depth);
        }
    }

    // Writes one line for the schema, then its properties, items and alternatives below it.
    private void schema(Writer out, String label, JsonNode node, String description, int depth) {
        if (out.overflowed()) {
            return;
        }
        if (node == null || node.isMissingNode() || node.isNull()) {
            out.line(depth, label + sentence(description));
            return;
        }

        if (node.has("$ref")) {
            String ref = text(node.get("$ref"));
            String name = ref.substring(ref.lastIndexOf('/') + 1);
            if (!ref.startsWith("#")) {
                out.line(depth, label + ": " + ref + " (outside this document, not fetched)" + sentence(description));
                return;
            }

            JsonNode target = out.pointer(ref);
            if (target == null) {
                out.line(depth, label + ": " + name + " (not found in this document)" + sentence(description));
                return;
            }
            if (out.expanding.contains(ref) || out.hops == 0 || depth >= MAX_DEPTH) {
                out.line(depth, label + ": " + name + sentence(description));
                return;
            }

            out.expanding.add(ref);
            out.hops--;
            body(out, label + ": " + name, target,
                    description.isEmpty() ? text(node.path("description")) : description, depth);
            out.hops++;
            out.expanding.remove(ref);
            return;
        }

        body(out, label + ": " + type(node), node, description, depth);
    }

    private void body(Writer out, String heading, JsonNode schema, String description, int depth) {
        List<String> notes = new ArrayList<>();
        if (schema.path("nullable").asBoolean(false)) {
            notes.add("nullable");
        }
        if (schema.path("readOnly").asBoolean(false)) {
            notes.add("read only");
        }
        if (schema.path("writeOnly").asBoolean(false)) {
            notes.add("write only");
        }
        if (schema.path("deprecated").asBoolean(false)) {
            notes.add("deprecated");
        }
        for (String limit : LIMITS) {
            if (schema.has(limit)) {
                notes.add(limit + " " + scalar(schema.get(limit)));
            }
        }
        if (schema.path("enum").isArray()) {
            List<String> values = new ArrayList<>();
            schema.get("enum").forEach(value -> values.add(scalar(value)));
            values.sort(null);
            notes.add("one of " + String.join(", ", values));
        }

        String own = description.isEmpty() ? text(schema.path("description")) : description;
        out.line(depth, heading + (notes.isEmpty() ? "" : " (" + String.join(", ", notes) + ")") + sentence(own));
        if (depth >= MAX_DEPTH) {
            return;
        }

        Set<String> required = new HashSet<>();
        schema.path("required").forEach(name -> required.add(text(name)));

        for (Map.Entry<String, JsonNode> property : sorted(schema.path("properties")).entrySet()) {
            JsonNode value = property.getValue();
            schema(out, property.getKey() + flags(required.contains(property.getKey()), false), value, "", depth + 1);
        }

        if (schema.path("additionalProperties").isObject()) {
            schema(out, "other keys", schema.get("additionalProperties"), "", depth + 1);
        }
        if (schema.has("items")) {
            schema(out, "items", schema.get("items"), "", depth + 1);
        }

        for (String combiner : List.of("allOf", "oneOf", "anyOf")) {
            JsonNode options = schema.path(combiner);
            for (int index = 0; index < options.size(); index++) {
                schema(out, words(combiner) + " " + (index + 1), options.get(index), "", depth + 1);
            }
        }
    }

    private static String type(JsonNode schema) {
        JsonNode type = schema.path("type");
        List<String> names = new ArrayList<>();
        if (type.isArray()) {
            type.forEach(name -> names.add(text(name)));
        } else {
            names.add(text(type));
        }
        names.removeIf(String::isEmpty);

        String text = names.isEmpty() ? "any" : String.join(" or ", names);
        String format = text(schema.path("format"));
        return format.isEmpty() ? text : text + " (" + format + ")";
    }

    private static String words(String combiner) {
        return switch (combiner) {
            case "allOf" -> "all of";
            case "oneOf" -> "one of";
            default -> "any of";
        };
    }

    private static String flags(boolean required, boolean deprecated) {
        if (required && deprecated) {
            return " (required, deprecated)";
        }

        return required ? " (required)" : deprecated ? " (deprecated)" : "";
    }

    private static String sentence(String description) {
        String text = TextNormalizer.normalize(description);
        return text.isEmpty() ? "" : ". " + text;
    }

    private static String scalar(JsonNode value) {
        return value.isValueNode() ? text(value) : value.toString();
    }

    // The text of a string, number or boolean, and "" for anything else.
    private static String text(JsonNode node) {
        return node != null && (node.isString() || node.isNumber() || node.isBoolean()) ? node.asString() : "";
    }

    // Object keys in a stable order, whatever order the file lists them in.
    private static Map<String, JsonNode> sorted(JsonNode node) {
        Map<String, JsonNode> entries = new TreeMap<>();
        if (node != null && node.isObject()) {
            node.properties().forEach(entry -> entries.put(entry.getKey(), entry.getValue()));
        }

        return entries;
    }

    private static JsonNode local(JsonNode root, JsonNode node) {
        JsonNode target = at(root, text(node.path("$ref")));
        return target == null ? node : target;
    }

    // Resolves a JSON pointer inside this document, such as #/components/schemas/Charge. Null when there is none.
    private static JsonNode at(JsonNode root, String ref) {
        if (!ref.startsWith("#/")) {
            return null;
        }

        try {
            JsonNode target = root.at(ref.substring(1));
            return target.isMissingNode() ? null : target;
        } catch (IllegalArgumentException malformed) {
            return null;
        }
    }

    // Collects the lines of one operation and stops once it is longer than a section may be.
    private static final class Writer {

        private final JsonNode root;
        private final StringBuilder text = new StringBuilder();
        private final Set<String> expanding = new HashSet<>();
        private int hops;
        private boolean overflowed;

        private Writer(JsonNode root, int hops) {
            this.root = root;
            this.hops = hops;
        }

        void line(int depth, String content) {
            String normalized = TextNormalizer.normalize(content);
            if (normalized.isEmpty() || overflowed) {
                return;
            }
            if (text.length() + normalized.length() + depth * 2 + 1 > MAX_SECTION_CHARS) {
                overflowed = true;
                return;
            }

            if (!text.isEmpty()) {
                text.append('\n');
            }
            text.append("  ".repeat(depth)).append(normalized);
        }

        // Follows a reference to a parameter, request body, response or header inside the document.
        JsonNode resolve(JsonNode node) {
            return local(root, node);
        }

        JsonNode pointer(String ref) {
            return at(root, ref);
        }

        boolean overflowed() {
            return overflowed;
        }

        String text() {
            return overflowed ? text + "\nThe rest of this operation is too long to show." : text.toString();
        }
    }
}
