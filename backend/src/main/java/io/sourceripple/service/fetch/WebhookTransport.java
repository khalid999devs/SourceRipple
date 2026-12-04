package io.sourceripple.service.fetch;

import java.time.Duration;
import java.util.Map;

// Sends a webhook through the same SSRF checks as page fetches. Redirects are never followed.
public interface WebhookTransport {

    // Returns the HTTP status, or throws a fetch exception when the target is blocked or unreachable.
    int post(String url, Map<String, String> headers, byte[] body, Duration timeout);
}
