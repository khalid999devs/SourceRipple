# REST API and webhooks

The API lives under `/api/v1` (JSON, camelCase, UUID IDs, ISO-8601 UTC). Interactive docs: Swagger UI at
`/swagger-ui.html`, OpenAPI document at `/v3/api-docs`.

| Controller | Main paths | Purpose |
|---|---|---|
| `AuthController` | `/api/v1/auth/register`, `/login`, `/me` | Register, sign in, current user |
| `OrganizationController`, `MemberController` | `/api/v1/organizations/{id}`, `/members` | Organization and its members |
| `ProjectController` | `/api/v1/organizations/{id}/projects`, `/api/v1/projects/{id}` | Project CRUD and summary |
| `WatchController` | `/api/v1/projects/{id}/watches`, `/api/v1/watches/{id}`, `/versions`, `/runs` | Source CRUD, preview, sections, history, **Check now** |
| `ChangeController` | `/api/v1/projects/{id}/changes`, `/api/v1/changes/{id}` | Change evidence |
| `DependencyController` | `/api/v1/projects/{id}/dependencies`, `/api/v1/dependencies/{id}` | Dependency CRUD |
| `ImpactController` | `/api/v1/projects/{id}/impacts`, `/api/v1/impacts/{id}` | List impacts and change their review status |
| `ApiKeyController` | `/api/v1/projects/{id}/api-keys`, `/api/v1/api-keys/{id}` | Project API keys for scripts and AI agents (maintainers only) |
| `NotificationController` | `/api/v1/notifications` | In-app notifications (hidden in the web app) |
| `WebhookController` | `/api/v1/projects/{id}/webhooks`, `/api/v1/webhooks/{id}` | Webhook CRUD and delivery log |
| `AdminController` | `/api/v1/admin/users`, `/api/v1/admin/users/{userId}/roles` | Users and roles |
| `SchedulerController` | `/internal/scheduler/tick` | External scheduler tick (tick token) |
| `DemoController` | `/demo/vendor/*`, `/demo/receiver`, `/api/v1/admin/demo/fixture`, `/api/v1/admin/demo/receiver/events` | Demo kit, only when enabled |
| `SpaController` | app pages such as `/login` and `/projects/...` | Sends the SPA's `index.html` |

`POST` creates (201 with a `Location` header), `GET` reads, `PATCH` or `PUT` updates, and `DELETE` removes (204).

**Errors.** Every error has the same JSON shape from one global handler: `error` (a code such as `VALIDATION_FAILED`, `NOT_FOUND` or `SOURCE_FETCH_BLOCKED`), `message`, `requestId`, `retryable` and, for validation, `fieldErrors`. The request ID is also in the logs, so one error can be traced end to end.

## Receiving webhooks

Each delivery is a JSON `POST` with `X-SR-Event-Id`, `X-SR-Event-Type`, `X-SR-Timestamp` (unix seconds) and
`X-SR-Signature: v1=<hex HMAC-SHA256(secret, timestamp + "." + rawBody)>`. A receiver should:

1. compute the HMAC over the raw bytes it received and compare it in constant time;
2. reject timestamps more than 5 minutes from its own clock;
3. deduplicate by `X-SR-Event-Id`, which stays the same across retries;
4. answer 2xx quickly. 408, 429, 5xx and network errors are retried after 1 m, 5 m, 30 m, 2 h and 6 h;
   other 4xx and every 3xx fail at once, and redirects are never followed.

## Slack and Discord

A maintainer can choose Slack or Discord in **Integrations → Webhooks → Add webhook** and paste the channel’s
incoming webhook URL (`https://hooks.slack.com/services/…` or `https://discord.com/api/webhooks/…`). The same
API takes `"kind": "SLACK"` or `"kind": "DISCORD"` on `POST /api/v1/projects/{projectId}/webhooks`.

- Each impact, or each source change if subscribed, becomes a short message with the source, the sections, the
  services affected and a link to the change. Long lists stop at ten lines.
- Messages use the same outbox as webhooks, so they are sent after the change is saved and retried on 408, 429
  and 5xx. They are not signed, because Slack and Discord do not check signatures.
- The URL lets anyone post to the channel, so it is stored encrypted and the API shows only its host and last
  four characters.
- Text from watched pages and dependency names is escaped. A page cannot mention `@everyone`, ping a person or
  hide a link, and Discord messages are sent with no mentions allowed.
