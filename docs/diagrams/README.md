# Diagrams

Each design pattern from PRD §11.5 has a class diagram, the call path that uses it and the test that proves it.

| Pattern | Where | Test |
|---|---|---|
| [Adapter](pattern-adapter.md) | `HtmlPageAdapter`, `RssFeedAdapter` behind `SourceAdapter` | U15, U16 |
| [Factory](pattern-factory.md) | `SourceAdapterFactory` picks the adapter by source kind | U14 |
| [Proxy](pattern-proxy.md) | `SafeFetchProxy` in front of `OkHttpWebFetcher` | U12, U13 |
| [Bridge](pattern-bridge.md) | `ChangeNotification` × `NotificationChannel` | U27 |
| [Flyweight](pattern-flyweight.md) | `ExtractionRuleSetPool` shares rule sets | U28 |
| [Singleton](pattern-singleton.md) | Spring singleton beans compared with GoF Singleton | U12, U13 |
