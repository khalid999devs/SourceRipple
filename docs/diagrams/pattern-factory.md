# Factory

`SourceAdapterFactory` indexes the registered adapters by source kind. It chooses
an adapter from the media type or a body prefix when the type is generic or
missing, then supplies the matching default rules.

```mermaid
classDiagram
    class SourceAdapterFactory {
        +select(mediaType, body) SourceAdapter
        +adapt(mediaType, body, charset, baseUrl) NormalizedDocument
    }
    WatchPreviewService --> SourceAdapterFactory : adapts fetched content
    SourceAdapterFactory --> SourceAdapter : selects registered instance
    SourceAdapterFactory --> ExtractionRuleSetPool : gets default rules
    SourceAdapter <|.. HtmlPageAdapter
    SourceAdapter <|.. RssFeedAdapter
```

## Call path

`WatchPreviewService.preview` passes the fetched media type and body to
`SourceAdapterFactory.adapt`. The factory calls `select`, gets default rules for the
adapter's kind and calls the selected adapter.

## Evidence

[U14 · SourceAdapterFactoryTest](../../backend/src/test/java/io/sourceripple/content/application/SourceAdapterFactoryTest.java)
checks that the content type picks the adapter and that a format that is
neither HTML nor a feed is rejected.
