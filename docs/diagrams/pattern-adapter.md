# Adapter

The HTML and RSS adapters convert different document formats into the same
`NormalizedDocument` contract. Downstream versioning compares normalized sections
for both formats.

```mermaid
classDiagram
    class SourceAdapter {
        <<interface>>
        +kind() SourceKind
        +adapt(body, charset, baseUrl, rules) NormalizedDocument
    }
    SourceAdapter <|.. HtmlPageAdapter
    SourceAdapter <|.. RssFeedAdapter
    SourceAdapter ..> NormalizedDocument : returns
    NormalizedDocument --> NormalizedSection : contains
```

## Call path

`WatchPreviewService.preview` calls `SourceAdapterFactory.adapt`, which calls
`SourceAdapter.adapt` on the selected HTML or feed adapter.

## Evidence

[U15 · HtmlPageAdapterTest](../../backend/src/test/java/io/sourceripple/content/infrastructure/HtmlPageAdapterTest.java)
checks stable section keys and ignores page chrome.
[U16 · RssFeedAdapterTest](../../backend/src/test/java/io/sourceripple/content/infrastructure/RssFeedAdapterTest.java)
checks stable item keys and verifies that adding a feed item preserves existing sections.
