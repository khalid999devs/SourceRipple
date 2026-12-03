# Proxy

`SafeFetchProxy` exposes the same `WebFetcher` interface as its HTTP delegate.
It validates outbound requests and redirects, applies robots policy, and
bounds concurrent requests and the time budget. The transport also enforces
network address and response limits.

```mermaid
classDiagram
    class WebFetcher {
        <<interface>>
        +fetch(request) FetchResult
    }
    WebFetcher <|.. SafeFetchProxy
    WebFetcher <|.. OkHttpWebFetcher
    SafeFetchProxy --> WebFetcher : delegates allowed fetches
    SafeFetchProxy --> UrlCanonicalizer : validates URL
    SafeFetchProxy --> RobotsPolicyService : checks policy
    OkHttpWebFetcher --> OkHttpClient : executes HTTP
    FetchConfig ..> SafeFetchProxy : wires
    FetchConfig ..> OkHttpWebFetcher : creates delegate
```

## Call path

`WatchPreviewService.preview` calls the configured `WebFetcher`. The
`SafeFetchProxy.fetch` implementation checks policy and sends allowed requests
through `OkHttpWebFetcher.fetch`.

## Evidence

[U12/U13 · SafeFetchProxyTest](../../backend/src/test/java/io/sourceripple/source/infrastructure/fetch/SafeFetchProxyTest.java)
covers blocked destinations, redirect validation, robots checks and the shared
deadline.
[OkHttpWebFetcherTest](../../backend/src/test/java/io/sourceripple/source/infrastructure/fetch/OkHttpWebFetcherTest.java)
covers transport-level address guards and response limits.
