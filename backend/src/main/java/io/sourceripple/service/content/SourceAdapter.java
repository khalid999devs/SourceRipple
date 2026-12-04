package io.sourceripple.service.content;

import io.sourceripple.entity.enums.SourceKind;
import java.nio.charset.Charset;

// Adapter pattern. HtmlPageAdapter and RssFeedAdapter turn their format into the same NormalizedDocument.
public interface SourceAdapter {

    SourceKind kind();

    // Turns a fetched document into sections. declaredCharset is null when the server did not send one.
    NormalizedDocument adapt(byte[] body, Charset declaredCharset, String baseUrl, ExtractionRuleSet rules);
}
