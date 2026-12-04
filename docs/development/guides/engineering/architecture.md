# Architecture guide

Implementation view of PRD §11 (shape, packages, execution model, patterns). The PRD decides *what*; this guide fixes *where* code goes.

## Shape (DEC-03, DEC-04)
One Spring Boot application in one container. It serves the REST API, the built SPA (marketing + app), the demo kit and the monitoring engine. PostgreSQL is the only stateful dependency, with no broker, no Redis and no second service. See the diagram in PRD §11.1.

## Package layout (PRD §11.2)
Root package `io.sourceripple`, organized in plain layers like the lab reference project. Feature sub-folders keep the bigger layers easy to scan, and the feature names are the same in every layer.

```
io/sourceripple/
├─ SourceRippleApplication.java
├─ config/              @Configuration classes, SecurityConfig, SourceRippleProperties, RequestIdFilter
├─ controller/          @RestController classes, one per resource
├─ dto/<feature>/       request and response records
├─ entity/              JPA entities, entity/enums/ for their enums
├─ exception/           ApiException family, ErrorCode, ApiError, GlobalExceptionHandler
├─ repository/          Spring Data repositories
├─ security/            AccessPolicy, login, session, CSRF cookie, 401 and 403 handlers, rate limiter
└─ service/<feature>/   business logic and transactions
```

The feature folders are `admin`, `auth`, `change`, `content`, `demo`, `dependency`, `fetch`, `impact`, `monitor`, `notification`, `organization`, `project`, `watch`, `webhook`.

Tests live under `backend/src/test/java/io/sourceripple/`, grouped by type first and feature second.

```
unit/<feature>/          *Test, JUnit and Mockito, no Spring context
integration/<feature>/   *IT, full Spring Boot with MockMvc and a Testcontainers PostgreSQL
repository/<feature>/    *IT, repository and schema checks
support/                 AbstractIntegrationTest, TestcontainersConfiguration, Fixtures
```

## Layering rules (PRD §11.2)
1. **Controllers** validate input, call a service and return a DTO. No business logic and no repositories.
2. **Services** own transactions (`@Transactional`) and authorization (`@PreAuthorize`, `AccessPolicy`). A service may call repositories and other services.
3. **Repositories** are plain Spring Data interfaces. Projections used by one query are nested in their repository.
4. **Entities never leave the service layer.** Services return DTOs, built with a static `from(...)` method on the response record.
5. **Access checks** go through `AccessPolicy`, which reads the owning organization of a project, watch, dependency, change, impact or webhook straight from its repository. A client never sends an `organizationId` to be trusted.

Some services stay separate on purpose because Spring transactions only apply when a call crosses a bean boundary. `MonitorService` runs without a transaction and calls `MonitorScheduler` and `CheckOutcomeService` for the short transactions, `WatchService` uses `WatchCreationStore` the same way, and `WebhookDeliveryService` posts with no transaction open.

## Execution model (DEC-08, PRD §11.3)
- **No business work after the HTTP response is sent.** Work runs inside a request (preview, watch create, manual check, tick) or on the internal scheduler thread.
- **One entry point:** `MonitorService.runDueWork(Duration budget)` is called by `InternalSchedulerLoop` (every 60 s, mode `internal`/`both`) and by `SchedulerController` (tick, mode `external`/`both`).
- **Check pipeline** (per claimed source):

```mermaid
sequenceDiagram
  participant M as MonitorService
  participant S as MonitorScheduler
  participant F as SafeFetchProxy
  participant A as SourceAdapterFactory
  participant T as CheckOutcomeService (@Transactional)
  participant D as WebhookDeliveryService
  M->>S: claimDue(batch) (short tx, FOR UPDATE SKIP LOCKED, lease 5 min)
  M->>F: fetch (no DB transaction open)
  M->>A: adapt → NormalizedDocument
  M->>T: success(work, response, doc)
  T->>T: version + sections → ChangeEvent + evidence → ImpactService → NotificationDispatcher (in-app rows + outbox rows) → monitor_runs
  T-->>M: committed result
  M->>D: dispatchQueued(changeEventId) (after commit, same thread)
```

- **Catch-up:** overdue sources are processed on the next loop or tick.
- **Concurrency:** leases make loop, tick and manual check mutually exclusive per source; the tick itself is single-flight (409 `TICK_IN_PROGRESS`).
- **Per environment:** local `internal`; Render `both` + GitHub cron tick every 3 h; Cloud Run `external` + Cloud Scheduler hourly.

## Security chains (PRD §6.3, §18 OBS-1, §19.2)
Four ordered `SecurityFilterChain` beans in `config/SecurityConfig`, most specific first.

| Order | Chain | Matcher | Auth | Built in |
|---|---|---|---|---|
| 1 | Metrics | `/actuator/prometheus` | HTTP Basic (metrics credential), stateless | 9 |
| 2 | Tick | `/internal/scheduler/tick` | `X-SR-Tick-Token`, stateless | 5 |
| 3 | Demo receiver | `/demo/receiver` | none, the receiver checks the webhook signature itself | 8 |
| 4 | Session | everything else | Session cookie + CSRF, URL rules of §6.3 | 2 |

## Design patterns (PRD §11.5)
| Pattern | Classes | Phase | Owner | Test |
|---|---|---|---|---|
| Adapter | `service/content/SourceAdapter` ← `HtmlPageAdapter`, `RssFeedAdapter`, target `NormalizedDocument` | 4 | Ajoy | U15, U16 |
| Factory | `service/content/SourceAdapterFactory` | 4 | Ajoy | U14 |
| Proxy | `service/fetch/WebFetcher` ← `SafeFetchProxy` wrapping `OkHttpWebFetcher`, wired in `config/FetchConfig` | 4 | Ajoy | U12, U13 |
| Flyweight | `service/content/ExtractionRuleSetPool` sharing immutable `ExtractionRuleSet` | 4 | Ajoy | U28 |
| Singleton | `service/fetch/GlobalFetchLimits` (private constructor, built once, `getInstance()`, also exposed as a bean by `config/FetchLimitsConfig`) | 4 | Ajoy | U12/U13 |
| Bridge | Abstraction `service/notification/ChangeNotification` (`ImpactNotification`, `SourceChangeNotification`) × implementor `NotificationChannel` (`InAppChannel`, `WebhookChannel`), driven by `NotificationDispatcher` | 8 | Imrul | U27 |

Supporting patterns (documented, not counted): Repository, DTO, Transactional Outbox (`webhook_deliveries`), Strategy-like `BackoffPolicy`, layered architecture. Diagrams are drawn in Phase 10 under `docs/diagrams/`.

## Frontend shape
One SPA with two code-split shells (marketing, app). See [frontend-conventions.md](frontend-conventions.md). In production the SPA is copied into `src/main/resources/static` by the Dockerfile and served same-origin, so no CORS (NFR-SEC-8).
