package io.sourceripple.source.application.fetch;

import java.time.Duration;
import java.util.Map;

/** Sends a webhook through the same SSRF guards as page fetches; redirects are never followed. */
public interface WebhookTransport {

    /** Returns the HTTP status; throws the fetch failure exceptions for blocked or unreachable targets. */
    int post(String url, Map<String, String> headers, byte[] body, Duration timeout);
}
