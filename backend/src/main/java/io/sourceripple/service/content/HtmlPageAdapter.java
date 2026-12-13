package io.sourceripple.service.content;

import io.sourceripple.entity.enums.SourceKind;
import java.nio.charset.Charset;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.Node;
import org.jsoup.nodes.TextNode;
import org.jsoup.select.Evaluator;
import org.jsoup.select.NodeFilter;
import org.jsoup.select.NodeTraversor;
import org.springframework.stereotype.Component;

@Component
public class HtmlPageAdapter implements SourceAdapter {

    static final String INTRO_KEY = "_intro";

    private static final Set<String> TEXT_BLOCKS = Set.of("p", "li", "pre", "blockquote", "dt", "dd", "figcaption");
    private static final String SCRIPT_ROOTS = "#root, #app, #__next, #__nuxt, #svelte, [data-reactroot], app-root";

    @Override
    public SourceKind kind() {
        return SourceKind.HTML;
    }

    @Override
    public NormalizedDocument adapt(byte[] body, Charset declaredCharset, String baseUrl, ExtractionRuleSet rules) {
        Document document = JsoupDocuments.html(body, declaredCharset, baseUrl);
        String title = TextNormalizer.normalize(document.title());
        boolean scriptMounted = isScriptMounted(document);

        rules.removedElements().ifPresent(removed -> document.select(removed).remove());
        List<Element> roots = mainContent(document, rules);
        List<NormalizedSection> sections = new SectionBuilder(roots, rules.maxHeadingLevel()).build();

        if (title.isEmpty()) {
            title = sections.stream()
                    .map(NormalizedSection::title)
                    .filter(heading -> !heading.isEmpty())
                    .findFirst()
                    .orElse("");
        }

        return NormalizedDocument.of(SourceKind.HTML, title, sections, scriptMounted);
    }

    private static boolean isScriptMounted(Document document) {
        boolean hasScripts = !document.select("script").isEmpty();
        return hasScripts && document.select(SCRIPT_ROOTS).stream().anyMatch(root -> root.text().isBlank());
    }

    // The first selector that matches wins. When it matches several elements, such as one <article> per changelog
    // entry, every one that is not inside another is read in page order.
    private static List<Element> mainContent(Document document, ExtractionRuleSet rules) {
        for (Evaluator selector : rules.mainContent()) {
            List<Element> candidates = document.select(selector);
            if (!candidates.isEmpty()) {
                return outermost(candidates);
            }
        }

        return List.of(document.body());
    }

    private static List<Element> outermost(List<Element> candidates) {
        if (candidates.size() == 1) {
            return candidates;
        }

        Set<Element> all = Collections.newSetFromMap(new IdentityHashMap<>());
        all.addAll(candidates);
        return candidates.stream()
                .filter(candidate -> candidate.parents().stream().noneMatch(all::contains))
                .toList();
    }

    private static class SectionBuilder implements NodeFilter {

        private final List<Element> roots;
        private final Set<Element> rootSet = Collections.newSetFromMap(new IdentityHashMap<>());
        private final int maxHeadingLevel;
        private final List<NormalizedSection> sections = new ArrayList<>();
        private final SectionKeys keys = new SectionKeys();
        private final Deque<HeadingPart> path = new ArrayDeque<>();
        private final List<String> currentText = new ArrayList<>();
        private final StringBuilder inlineText = new StringBuilder();

        private String currentKey = keys.assign(INTRO_KEY);
        private String currentTitle = "";

        SectionBuilder(List<Element> roots, int maxHeadingLevel) {
            this.roots = roots;
            this.rootSet.addAll(roots);
            this.maxHeadingLevel = maxHeadingLevel;
        }

        List<NormalizedSection> build() {
            roots.forEach(root -> NodeTraversor.filter(this, root));
            finishSection();
            return sections;
        }

        @Override
        public FilterResult head(Node node, int depth) {
            if (node instanceof TextNode text) {
                inlineText.append(text.getWholeText());
                return FilterResult.CONTINUE;
            }
            if (!(node instanceof Element element) || isRoot(element)) {
                return FilterResult.CONTINUE;
            }

            int level = headingLevel(element);
            if (level > 0) {
                startSection(element, level);
                return FilterResult.SKIP_ENTIRELY;
            }
            if (element.nameIs("table")) {
                flushInline();
                tableRows(element).forEach(this::addText);
                return FilterResult.SKIP_ENTIRELY;
            }
            if (TEXT_BLOCKS.contains(element.normalName())) {
                flushInline();
                addText(element.text());
                return FilterResult.SKIP_ENTIRELY;
            }
            if (element.nameIs("br")) {
                inlineText.append(' ');
            } else if (element.isBlock()) {
                flushInline();
            }

            return FilterResult.CONTINUE;
        }

        @Override
        public FilterResult tail(Node node, int depth) {
            if (node instanceof Element element && element.isBlock()) {
                flushInline();
            }

            return FilterResult.CONTINUE;
        }

        private boolean isRoot(Element element) {
            return rootSet.contains(element);
        }

        private int headingLevel(Element element) {
            String tag = element.normalName();
            if (tag.length() == 2 && tag.charAt(0) == 'h' && Character.isDigit(tag.charAt(1))) {
                int level = tag.charAt(1) - '0';
                return level <= maxHeadingLevel ? level : 0;
            }

            return 0;
        }

        private void startSection(Element heading, int level) {
            finishSection();

            String title = TextNormalizer.normalize(heading.text());

            while (!path.isEmpty() && path.peekLast().level() >= level) {
                path.removeLast();
            }

            String slug = TextNormalizer.slugify(title);
            path.addLast(new HeadingPart(level, slug.isEmpty() ? "section" : slug));

            String anchor = anchorOf(heading);
            String base = anchor != null
                    ? anchor
                    : path.stream().map(HeadingPart::slug).collect(Collectors.joining("/"));
            currentKey = keys.assign(base);
            currentTitle = title;
        }

        private static String anchorOf(Element heading) {
            if (!heading.id().isBlank()) {
                return heading.id().trim();
            }

            Element inner = heading.selectFirst("a[id], a[name]");
            if (inner != null) {
                return inner.hasAttr("id") ? inner.id().trim() : inner.attr("name").trim();
            }

            Element previous = heading.previousElementSibling();
            if (previous != null && previous.nameIs("a") && previous.text().isBlank()) {
                String name = previous.hasAttr("id") ? previous.id() : previous.attr("name");
                return name.isBlank() ? null : name.trim();
            }

            return null;
        }

        private void flushInline() {
            addText(inlineText.toString());
            inlineText.setLength(0);
        }

        private void addText(String raw) {
            String text = TextNormalizer.normalize(raw);
            if (!text.isEmpty()) {
                currentText.add(text);
            }
        }

        private void finishSection() {
            flushInline();
            String text = String.join("\n", currentText);
            boolean emptyIntro = currentKey.equals(INTRO_KEY) && text.isEmpty();
            if (!emptyIntro) {
                sections.add(NormalizedSection.of(currentKey, currentTitle, text));
            }

            currentText.clear();
        }

        private static List<String> tableRows(Element table) {
            return table.select("tr").stream()
                    .map(row -> row.select("th, td").stream()
                            .map(cell -> TextNormalizer.normalize(cell.text()))
                            .collect(Collectors.joining(" | ")))
                    .filter(row -> !row.isBlank())
                    .toList();
        }

        private record HeadingPart(int level, String slug) {}
    }
}
