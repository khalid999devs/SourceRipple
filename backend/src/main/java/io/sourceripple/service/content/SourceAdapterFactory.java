package io.sourceripple.service.content;

import io.sourceripple.entity.enums.SourceKind;
import io.sourceripple.exception.UnsupportedContentException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

// Factory pattern. Picks the right SourceAdapter from the content type, or by sniffing the first bytes.
// JSON and YAML always go to OpenApiAdapter, which says so when a file is not an OpenAPI 3 document.
@Component
public class SourceAdapterFactory {

    private static final Set<String> HTML_TYPES = Set.of("text/html", "application/xhtml+xml");
    private static final Set<String> FEED_TYPES = Set.of("application/rss+xml", "application/atom+xml");
    public static final Set<String> OPENAPI_TYPES = Set.of("application/json", "application/yaml", "application/x-yaml",
            "text/yaml", "text/x-yaml", "application/vnd.oai.openapi", "application/vnd.oai.openapi+json");
    // An "openapi:" or "swagger:" key near the top, in JSON or YAML. Files served as text/plain, as raw files on
    // GitHub are, are recognised by it.
    private static final Pattern OPENAPI_KEY = Pattern.compile("(?m)(^|[{,])\\s*[\"']?(openapi|swagger)[\"']?\\s*:");
    private static final int SNIFF_BYTES = 1024;

    private final Map<SourceKind, SourceAdapter> adapters = new EnumMap<>(SourceKind.class);
    private final ExtractionRuleSetPool rules;

    public SourceAdapterFactory(List<SourceAdapter> adapters, ExtractionRuleSetPool rules) {
        adapters.forEach(adapter -> this.adapters.put(adapter.kind(), adapter));
        this.rules = rules;
    }

    public SourceAdapter select(String mediaType, byte[] body) {
        return adapters.get(detect(mediaType, body));
    }

    public NormalizedDocument adapt(String mediaType, byte[] body, Charset declaredCharset, String baseUrl) {
        SourceAdapter adapter = select(mediaType, body);
        return adapter.adapt(body, declaredCharset, baseUrl, rules.defaultFor(adapter.kind()));
    }

    static SourceKind detect(String mediaType, byte[] body) {
        String type = mediaType == null ? "" : mediaType.toLowerCase(Locale.ROOT);
        if (HTML_TYPES.contains(type)) {
            return SourceKind.HTML;
        }
        if (FEED_TYPES.contains(type)) {
            return SourceKind.RSS;
        }
        if (OPENAPI_TYPES.contains(type)) {
            return SourceKind.OPENAPI;
        }

        String head = new String(body, 0, Math.min(body.length, SNIFF_BYTES), StandardCharsets.ISO_8859_1)
                .toLowerCase(Locale.ROOT);
        String start = head.replaceFirst("^\u00ef\u00bb\u00bf", "").stripLeading();
        if (!start.startsWith("<") && OPENAPI_KEY.matcher(start).find()) {
            return SourceKind.OPENAPI;
        }
        if (head.contains("<rss") || head.contains("<feed") || head.contains("<rdf:rdf")) {
            return SourceKind.RSS;
        }
        if (head.contains("<!doctype html") || head.contains("<html")) {
            return SourceKind.HTML;
        }

        throw new UnsupportedContentException(
                "This content is not an HTML page, an RSS or Atom feed or an OpenAPI 3 document.");
    }
}
