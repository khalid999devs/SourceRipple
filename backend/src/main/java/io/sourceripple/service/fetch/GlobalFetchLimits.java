package io.sourceripple.service.fetch;

import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

// Singleton pattern. One set of fetch limits for the whole app, created once by FetchLimitsConfig.
public final class GlobalFetchLimits {

    private static volatile GlobalFetchLimits instance;

    // JSON, YAML and plain text files, where OpenAPI documents are served. Some are larger than any web page.
    private static final Set<String> API_DOCUMENT_TYPES = Set.of("application/json", "application/yaml",
            "application/x-yaml", "text/yaml", "text/x-yaml", "application/vnd.oai.openapi",
            "application/vnd.oai.openapi+json", "text/plain");

    private final Duration connectTimeout;
    private final Duration readTimeout;
    private final Duration totalTimeout;
    private final long maxCompressedBytes;
    private final long maxDecodedBytes;
    private final int maxRedirects;
    private final int concurrency;
    private final Duration perHostGap;
    private final Set<Integer> allowedPorts;
    private final Set<String> allowedContentTypes;
    private final long largePageBytes;
    private final long apiDocumentBytes;

    private GlobalFetchLimits(Builder builder) {
        connectTimeout = Objects.requireNonNull(builder.connectTimeout);
        readTimeout = Objects.requireNonNull(builder.readTimeout);
        totalTimeout = Objects.requireNonNull(builder.totalTimeout);
        maxCompressedBytes = builder.maxCompressedBytes;
        maxDecodedBytes = builder.maxDecodedBytes;
        maxRedirects = builder.maxRedirects;
        concurrency = builder.concurrency;
        perHostGap = Objects.requireNonNull(builder.perHostGap);
        allowedPorts = Set.copyOf(builder.allowedPorts);
        allowedContentTypes = builder.allowedContentTypes.stream()
                .map(type -> type.toLowerCase(Locale.ROOT))
                .collect(Collectors.toUnmodifiableSet());
        largePageBytes = builder.largePageBytes;
        apiDocumentBytes = builder.apiDocumentBytes;
    }

    // Builds the instance once. Later calls must pass the same limits.
    public static synchronized GlobalFetchLimits initialize(Builder builder) {
        GlobalFetchLimits candidate = new GlobalFetchLimits(builder);
        if (instance == null) {
            instance = candidate;
        } else if (!instance.equals(candidate)) {
            throw new IllegalStateException("GlobalFetchLimits is already initialized with different values");
        }

        return instance;
    }

    public static GlobalFetchLimits getInstance() {
        GlobalFetchLimits current = instance;
        if (current == null) {
            throw new IllegalStateException("GlobalFetchLimits has not been initialized");
        }

        return current;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static GlobalFetchLimits detached(Builder builder) {
        return new GlobalFetchLimits(builder);
    }

    public boolean allowsContentType(String mediaType) {
        return mediaType != null && allowedContentTypes.contains(mediaType.toLowerCase(Locale.ROOT));
    }

    // The most bytes read off the wire for a response of this media type. Pages keep the usual cap.
    public long compressedCap(String mediaType) {
        return apiDocument(mediaType) ? Math.max(maxCompressedBytes, apiDocumentBytes) : maxCompressedBytes;
    }

    // The most bytes a response of this media type may have once decompressed.
    public long decodedCap(String mediaType) {
        return apiDocument(mediaType) ? Math.max(maxDecodedBytes, apiDocumentBytes) : maxDecodedBytes;
    }

    private static boolean apiDocument(String mediaType) {
        return mediaType != null && API_DOCUMENT_TYPES.contains(mediaType.toLowerCase(Locale.ROOT));
    }

    public Duration connectTimeout() {
        return connectTimeout;
    }

    public Duration readTimeout() {
        return readTimeout;
    }

    public Duration totalTimeout() {
        return totalTimeout;
    }

    public long maxCompressedBytes() {
        return maxCompressedBytes;
    }

    public long maxDecodedBytes() {
        return maxDecodedBytes;
    }

    public int maxRedirects() {
        return maxRedirects;
    }

    public int concurrency() {
        return concurrency;
    }

    public Duration perHostGap() {
        return perHostGap;
    }

    public Set<Integer> allowedPorts() {
        return allowedPorts;
    }

    public long largePageBytes() {
        return largePageBytes;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof GlobalFetchLimits that && values().equals(that.values());
    }

    @Override
    public int hashCode() {
        return values().hashCode();
    }

    private List<Object> values() {
        return List.of(
                connectTimeout,
                readTimeout,
                totalTimeout,
                maxCompressedBytes,
                maxDecodedBytes,
                maxRedirects,
                concurrency,
                perHostGap,
                allowedPorts,
                allowedContentTypes,
                largePageBytes,
                apiDocumentBytes);
    }

    public static final class Builder {

        private Duration connectTimeout;
        private Duration readTimeout;
        private Duration totalTimeout;
        private long maxCompressedBytes;
        private long maxDecodedBytes;
        private int maxRedirects;
        private int concurrency;
        private Duration perHostGap;
        private Set<Integer> allowedPorts = Set.of();
        private Set<String> allowedContentTypes = Set.of();
        private long largePageBytes;
        private long apiDocumentBytes;

        private Builder() {}

        public Builder timeouts(Duration connect, Duration read, Duration total) {
            this.connectTimeout = connect;
            this.readTimeout = read;
            this.totalTimeout = total;
            return this;
        }

        public Builder byteCaps(long compressed, long decoded) {
            this.maxCompressedBytes = compressed;
            this.maxDecodedBytes = decoded;
            return this;
        }

        public Builder maxRedirects(int maxRedirects) {
            this.maxRedirects = maxRedirects;
            return this;
        }

        public Builder concurrency(int concurrency) {
            this.concurrency = concurrency;
            return this;
        }

        public Builder perHostGap(Duration perHostGap) {
            this.perHostGap = perHostGap;
            return this;
        }

        public Builder allowedPorts(Set<Integer> allowedPorts) {
            this.allowedPorts = allowedPorts;
            return this;
        }

        public Builder allowedContentTypes(Set<String> allowedContentTypes) {
            this.allowedContentTypes = allowedContentTypes;
            return this;
        }

        public Builder largePageBytes(long largePageBytes) {
            this.largePageBytes = largePageBytes;
            return this;
        }

        public Builder apiDocumentBytes(long apiDocumentBytes) {
            this.apiDocumentBytes = apiDocumentBytes;
            return this;
        }
    }
}
