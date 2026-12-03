# SourceRipple

**When a webpage changes, SourceRipple shows what changed, which of your projects may depend on
it, and how connected systems can respond.**

SourceRipple watches the public docs, policies and pages your software relies on, records
section-level diffs, matches them against dependencies you declare per project, and flags the
affected projects in a dashboard, by signed webhook, or to AI agents over MCP. It is open source
(Apache-2.0) and runs no paid AI.

> Status: early development (Phase 1, foundation). Live URLs are added after the first release.

| Deployment | URL |
|---|---|
| Render (primary) | _added in Phase 11_ |
| Google Cloud Run | _added in Phase 11_ |

## Contents

1. [Features and roles](#features-and-roles)
2. [Architecture](#architecture)
3. [Data model](#data-model)
4. [API](#api)
5. [Design patterns](#design-patterns)
6. [Run locally](#run-locally)
7. [Testing](#testing)
8. [CI/CD](#cicd)
9. [Deployment](#deployment)
10. [Observability](#observability)
11. [Team, license and notices](#team-license-and-notices)

## Features and roles

Core loop: **monitor a URL → version and section diff → match registered dependencies → impact →
review in the dashboard, signed webhook, or REST/MCP pull.**

_The full feature list is completed as features ship._

| Role | Guideline role | Summary |
|---|---|---|
| ADMIN | ADMIN | Manages users and roles, monitor runs and failing sources; pauses watches; runs demo controls |
| MAINTAINER | SELLER | Creates organizations and projects; configures watches, dependencies, webhooks and API keys; reviews impacts |
| REVIEWER | BUYER | Reads projects, changes and evidence in their organizations and triages impacts |

## Architecture

One Spring Boot modular monolith in one container serves the REST API, the bundled React SPA
(including the marketing site), the MCP endpoint, the demo kit and the monitoring engine.
PostgreSQL is the only stateful dependency.

```mermaid
flowchart LR
  subgraph Clients
    B[Browser SPA]
    R[Customer webhook receiver]
    A[AI agent / MCP client]
    T[Tick: GitHub Actions cron / Cloud Scheduler]
  end
  subgraph App[SourceRipple container - Spring Boot]
    SEC[Spring Security: session + CSRF / API key / tick token]
    API[REST controllers + DTOs]
    MCP[MCP tools]
    SVC[Application services]
    MON[Monitor engine: claim → fetch → extract → diff → impact]
    FETCH[SafeFetchProxy → OkHttp + DNS guard]
    OUT[Outbox dispatcher: webhooks]
    SPA[Static SPA]
  end
  DB[(PostgreSQL: Render / Neon / compose)]
  WEB[(Public web pages)]
  B --> SEC --> API --> SVC
  A --> SEC --> MCP --> SVC
  T --> SEC --> MON
  SVC --> MON --> FETCH --> WEB
  SVC --> DB
  MON --> DB
  OUT --> R
  SVC --> OUT
  B --> SPA
  PROM[Prometheus] -->|/actuator/prometheus| App
  GRAF[Grafana] --> PROM
```

**Execution model.** No business work runs after a response is sent. Checks run inside a request
or on the internal scheduler thread:

| Environment | `SOURCERIPPLE_SCHEDULER_MODE` | How checks run |
|---|---|---|
| Local / Compose | `internal` | Loop every 60 s |
| Render | `both` | Loop while awake, plus a GitHub Actions tick every 3 h |
| Cloud Run | `external` | Cloud Scheduler tick every hour |

**Repository layout**

| Path | Contents |
|---|---|
| `backend/` | Spring Boot (Java 21, Maven), modules under `io.sourceripple.*` |
| `frontend/` | React 19 + TypeScript + Vite SPA (pnpm) |
| `infra/` | Prometheus, Grafana provisioning, Cloud Run notes |
| `docs/` | Product requirements, development plan, diagrams |
| `scripts/` | Git hooks |

## Data model

PostgreSQL 17, schema owned by Flyway migrations, accessed through Spring Data JPA.

```mermaid
erDiagram
  USERS }o--o{ ROLES : "user_roles"
  USERS }o--o{ ORGANIZATIONS : "organization_members"
  USERS ||--o{ ORGANIZATIONS : owns
  ORGANIZATIONS ||--o{ PROJECTS : has
  ORGANIZATIONS ||--o{ SOURCES : "deduplicated URLs"
  PROJECTS ||--o{ WATCHES : has
  SOURCES ||--o{ WATCHES : "watched by"
  SOURCES ||--o{ SOURCE_VERSIONS : versions
  SOURCE_VERSIONS ||--o{ SOURCE_SECTIONS : sections
  SOURCES ||--o{ CHANGE_EVENTS : changes
  CHANGE_EVENTS ||--o{ CHANGE_EVENT_SECTIONS : evidence
  WATCHES ||--o{ DEPENDENCIES : declares
  CHANGE_EVENTS ||--o{ IMPACTS : causes
  DEPENDENCIES ||--o{ IMPACTS : "flagged by"
  PROJECTS ||--o{ IMPACTS : scopes
  PROJECTS ||--o{ WEBHOOK_ENDPOINTS : has
  WEBHOOK_ENDPOINTS ||--o{ WEBHOOK_DELIVERIES : attempts
  CHANGE_EVENTS ||--o{ WEBHOOK_DELIVERIES : "delivered as"
  PROJECTS ||--o{ API_KEYS : has
  SOURCES ||--o{ MONITOR_RUNS : runs
  USERS ||--o{ NOTIFICATIONS : receives
```

## API

REST under `/api/v1` (JSON, camelCase, UUID IDs, ISO-8601 UTC). Interactive docs: Swagger UI at
`/swagger-ui.html`, OpenAPI document at `/v3/api-docs`.

_The endpoint table is added as controllers ship._

| Controller | Base path | Purpose |
|---|---|---|
| | | |

### Receiving webhooks

Each delivery is a JSON `POST` with `X-SR-Event-Id`, `X-SR-Event-Type`, `X-SR-Timestamp` (unix seconds) and
`X-SR-Signature: v1=<hex HMAC-SHA256(secret, timestamp + "." + rawBody)>`. A receiver should:

1. compute the HMAC over the raw bytes it received and compare it in constant time;
2. reject timestamps more than 5 minutes from its own clock;
3. deduplicate by `X-SR-Event-Id`, which stays the same across retries;
4. answer 2xx quickly. 408, 429, 5xx and network errors are retried after 1 m, 5 m, 30 m, 2 h and 6 h;
   other 4xx and every 3xx fail at once, and redirects are never followed.

### API keys and MCP

A maintainer creates a project key (`POST /api/v1/projects/{id}/api-keys`). The key `sr_<prefix>_<secret>`
is shown once, and only its SHA-256 hash is stored. Send it as `Authorization: Bearer sr_…`. A key reads its
own project's watches, dependencies, changes and impacts. Other projects look missing (404), and a revoked
key gets 401. People, organizations, webhooks, keys and `/admin` are never reachable with a key.

Agents connect to the Streamable HTTP MCP endpoint at `/mcp` with the same header. The read tools are
`sourceripple_list_projects`, `sourceripple_list_impacts(projectId, since?, status?)` and
`sourceripple_get_change(changeId)`. Text copied from monitored pages is returned under
`untrusted_web_content`.

```json
{ "mcpServers": { "sourceripple": { "type": "http", "url": "https://<host>/mcp",
  "headers": { "Authorization": "Bearer sr_…" } } } }
```

## Design patterns

| Pattern | Where | Test | Diagram |
|---|---|---|---|
| Adapter | `SourceAdapter` ← `HtmlPageAdapter`, `RssFeedAdapter` | U15, U16 | [pattern-adapter.md](docs/diagrams/pattern-adapter.md) |
| Factory | `SourceAdapterFactory` | U14 | [pattern-factory.md](docs/diagrams/pattern-factory.md) |
| Proxy | `SafeFetchProxy` wrapping `OkHttpWebFetcher` | U12, U13 | [pattern-proxy.md](docs/diagrams/pattern-proxy.md) |
| Bridge | `ChangeNotification` × `NotificationChannel` | U27 | [pattern-bridge.md](docs/diagrams/pattern-bridge.md) |
| Flyweight | `ExtractionRuleSetPool` | U28 | [pattern-flyweight.md](docs/diagrams/pattern-flyweight.md) |
| Singleton | `GlobalFetchLimits` | U12, U13 | [pattern-singleton.md](docs/diagrams/pattern-singleton.md) |

## Run locally

**Prerequisites:** Docker with Compose v2. For development outside Docker: Java 21, Node.js 22
and pnpm (via `corepack enable`).

```sh
cp .env.example .env          # development-only placeholder values
docker compose up --build
```

| Service | URL |
|---|---|
| App | http://localhost:8080 |
| Health | http://localhost:8080/actuator/health |
| Grafana | http://localhost:3000 (credentials from `.env`) |
| Prometheus | http://localhost:9090 |

Stop and remove data with `docker compose down -v`.

**Development servers**

```sh
cd backend && ./mvnw spring-boot:run -Dspring-boot.run.profiles=local   # needs PostgreSQL and SPRING_DATASOURCE_* set
cd frontend && pnpm install && pnpm dev                                 # http://localhost:5173, proxies /api to :8080
```

Demo accounts: the seeder creates `maintainer@demo.local` and `reviewer@demo.local` (password from `SOURCERIPPLE_DEMO_USER_PASSWORD`) in Demo Org. Sign in with them on the normal login page to try the working version.

## Testing

| Suite | Naming | Runner | Command |
|---|---|---|---|
| Unit (service layer, JUnit 5 + Mockito) | `*Test` | Surefire | `cd backend && ./mvnw test` |
| Integration (MockMvc + Testcontainers PostgreSQL) | `*IT` | Failsafe | `cd backend && ./mvnw verify` |
| Frontend gate | — | — | `cd frontend && pnpm lint && pnpm typecheck && pnpm build` |

Integration tests need a running Docker daemon. Reports: `backend/target/surefire-reports`,
`backend/target/failsafe-reports`, coverage in `backend/target/site/jacoco` and `jacoco-it`.
CI uploads all of them as the `backend-reports` artifact.

The backend has 39 unit test classes (148 test methods) and 33 integration test classes (91 test methods). Parameterized cases expand in the CI count. Every PRD test ID (U1–U30 and I1–I16) maps to a class in the [test ID tracker](docs/development/PHASE_PLAN.md#test-id-ownership-tracker-prd-14).

**Security headers.** Every page and API response carries:
- a Content-Security-Policy that allows only this origin and `https://api.github.com` (for the star count);
- `Referrer-Policy: strict-origin-when-cross-origin`;
- `X-Content-Type-Options: nosniff`;
- `X-Frame-Options: DENY`.

`UnauthenticatedAccessIT` checks these headers.

## CI/CD

```mermaid
flowchart LR
  PR[Pull request / push to develop or main] --> BE[backend: ./mvnw verify]
  PR --> FE[frontend: lint, typecheck, build]
  BE --> DK[docker: build image, compose up, health check]
  FE --> DK
  DK -->|push to main| DEP[deploy: Render, Cloud Run]
```

- Branches: `main` (production), `develop` (integration), short-lived work branches.
- `main` and `develop` are protected: pull request with one approval from another member,
  required checks `backend`, `frontend`, `docker`, conversation resolution, no force pushes,
  admins included. Full rules: [CONTRIBUTING.md](CONTRIBUTING.md).
- Deployment verification: the deploy job polls `/actuator/info` until `git.commit` equals the
  released SHA.

## Deployment

_Step-by-step guides for Render + Render Postgres and Google Cloud Run + Neon + Cloud Scheduler are added
in Phase 11. Cloud Run notes: [infra/cloudrun/README.md](infra/cloudrun/README.md)._

**Environment variables** (full list with comments in [`.env.example`](.env.example)):

| Variable | Purpose |
|---|---|
| `SPRING_PROFILES_ACTIVE` | `local` or `prod` |
| `SPRING_DATASOURCE_URL` / `_USERNAME` / `_PASSWORD` | JDBC connection (`jdbc:postgresql://<host>:5432/<db>`; add `?sslmode=require` for Neon) |
| `PORT` | HTTP port (injected by Render and Cloud Run) |
| `SOURCERIPPLE_PUBLIC_BASE_URL` | Absolute base URL for links |
| `SOURCERIPPLE_ENCRYPTION_KEY` | AES-GCM key for webhook secrets (32 bytes, base64) |
| `SOURCERIPPLE_ADMIN_EMAIL` / `_PASSWORD` | Bootstrap admin |
| `SOURCERIPPLE_METRICS_USERNAME` / `_PASSWORD` | Basic auth for `/actuator/prometheus` |
| `SOURCERIPPLE_TICK_TOKEN` | Token for the scheduler tick endpoint |
| `SOURCERIPPLE_SCHEDULER_MODE` | `internal`, `external` or `both` |
| `SOURCERIPPLE_MIN_INTERVAL_HOURS` | Minimum watch interval |
| `SOURCERIPPLE_FETCH_ALLOW_PRIVATE_TARGETS` | SSRF exemption, local only |
| `SOURCERIPPLE_DEMO_ENABLED` / `_DEMO_WEBHOOK_SECRET` / `_DEMO_USER_PASSWORD` | Demo kit |
| `GIT_COMMIT` | Commit shown in `/actuator/info` (falls back to `RENDER_GIT_COMMIT`) |
| `JAVA_TOOL_OPTIONS` | JVM memory flags |
| `POSTGRES_DB` / `_USER` / `_PASSWORD` | Compose database |
| `GRAFANA_ADMIN_USER` / `_PASSWORD` | Compose Grafana |

## Observability

Spring Boot Actuator exposes `/actuator/health`, `/actuator/info` and `/actuator/prometheus`
(HTTP Basic with the metrics credential). Compose runs Prometheus (scrapes every 15 s) and Grafana
with a provisioned **SourceRipple Overview** dashboard: checks by outcome, fetch latency, changes,
impacts, reviews, webhook deliveries, due and failing sources, HTTP traffic, JVM and connection
pool panels.

## Team, license and notices

| Member | Responsibilities |
|---|---|
| Khalid (Lead) | Repository, CI/CD, infrastructure, integrations, observability, deployments |
| Ajoy | Core backend: identity, workspace, fetching, monitoring, diff, impacts |
| Imrul | Frontend foundation, product screens, notifications, webhooks UI, marketing site |

- Contributing: [CONTRIBUTING.md](CONTRIBUTING.md)
- Security: [SECURITY.md](SECURITY.md)
- License: [Apache-2.0](LICENSE)
- Third-party notices: [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)
