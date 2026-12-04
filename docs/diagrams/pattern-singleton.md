# Singleton

`GlobalFetchLimits` owns one immutable policy for the production JVM. A private
constructor and synchronized `initialize` enforce that identity. Repeated
initialization accepts equal settings and rejects conflicting ones.

Spring's default singleton scope gives one bean per application context.
`FetchLimitsConfig` exposes the same JVM-wide `GlobalFetchLimits` instance to
Spring-managed consumers so they can depend on it through injection.

```mermaid
classDiagram
    class GlobalFetchLimits {
        -GlobalFetchLimits(builder)
        +initialize(builder) GlobalFetchLimits$
        +getInstance() GlobalFetchLimits$
    }
    FetchLimitsConfig ..> GlobalFetchLimits : initializes bean
    WatchPreviewService --> GlobalFetchLimits : reads preview limits
    SafeFetchProxy --> GlobalFetchLimits : reads concurrency and redirect limits
    OkHttpWebFetcher --> GlobalFetchLimits : reads transport and size limits
```

## Call path

`FetchLimitsConfig.globalFetchLimits` builds the settings from
`SourceRippleProperties` and calls `GlobalFetchLimits.initialize`.
`FetchConfig` injects that policy into the proxy and HTTP fetcher.

## Evidence

[GlobalFetchLimitsTest](../../backend/src/test/java/io/sourceripple/shared/domain/GlobalFetchLimitsTest.java)
checks that the same limits return the same instance and that different limits are refused once it is built.
[U12/U13 · SafeFetchProxyTest](../../backend/src/test/java/io/sourceripple/source/infrastructure/fetch/SafeFetchProxyTest.java)
uses those limits while it blocks unsafe fetches.
