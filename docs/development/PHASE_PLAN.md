# Phase plan

Derived from PRD §21 (team, phases, calendar, collaboration, scope cuts) and §14 (test IDs). Each phase has its own file in [`phases/`](phases/) with the task checklist.

## Team

| Member | GitHub | Phases led | Role in other phases |
|---|---|---|---|
| **Khalid** (Lead, repository owner) | `khalid999devs` | 1, 3 (frontend foundation), 10–11 | Final UI mockups; app shell and tokens to the mockups before Phase 7 screens; then polish, verification and deployment once Ajoy and Imrul finish |
| **Ajoy** | `ajoycodes` | 2–7, plus the demo receiver and seeder (Phase 5) and the golden flow (Phase 6) | Reviews and merges Imrul's PRs; core bug fixes and pattern class diagrams (Phase 10); production smoke tests (Phase 11) |
| **Imrul** | `kayes2207054` | 8–9, plus the demo fixtures (Phase 5), in parallel with Ajoy | Reviews and merges Ajoy's PRs; motion and accessibility pass (Phase 10) |

## Phases at a glance

| # | Phase | Owner | Support / parallel | Depends on | PRD refs | Exit criteria (PRD §21.2) |
|---|---|---|---|---|---|---|
| 1 | [Foundation and scaffolding](phases/foundation/phase-01-foundation.md) | Lead | Ajoy, Imrul verify locally | — | §15.1–§15.3 (no deploy jobs), §16, §17.1, Q1–Q6 | Protected `main`/`develop`; CI green on the empty app; `docker compose up --build` starts app and db; every member has cloned the repo, run `scripts/setup-git-hooks.sh` and started the stack locally |
| 2 | [Data model, identity and access](phases/core/phase-02-identity-access.md) | Ajoy | Lead reviews | 1 | §6, §9, FR-AUTH, FR-ADM-1, NFR-SEC-2/3 | RBAC and auth tests green in CI |
| 3 | [Workspace and API foundation](phases/core/phase-03-workspace-api-frontend.md) | Ajoy | **Lead:** frontend foundation (§8.2–§8.4, S2, S15) | 2 | FR-ORG, FR-PRJ, FR-API | CRUD and error envelope green; login and logout work in the SPA |
| 4 | [Safe fetching and extraction](phases/core/phase-04-safe-fetch-extraction.md) | Ajoy | Lead reviews | 3 | NFR-SEC-1, FR-EXT-1..4, FR-WCH-1, FR-MON-7 | Preview returns sections for HTML and RSS; private targets blocked |
| 5 | [Monitoring engine and watches](phases/core/phase-05-monitoring-watches.md) | Ajoy | **Imrul:** demo fixtures; Ajoy also builds the demo receiver and seeder | 4 | FR-WCH-2..7, FR-EXT-5, FR-MON, FR-DEMO | Fixture watched, baseline READY, a re-check creates no duplicate version |
| 6 | [Change detection, dependencies, impacts](phases/core/phase-06-changes-impacts.md) | Ajoy | Imrul reviews | 5 | FR-EXT-6..9, FR-DEP, FR-IMP | **Golden flow (Appendix A version, change and impact results) green in CI**; webhook and MCP results verified in Phase 8 |
| 7 | [Baseline product screens](phases/core/phase-07-baseline-screens.md) | Ajoy | Imrul reviews UI conventions | 3 (shells), 6 | §8.5 S3–S8, S9 (table), S10, S14 | The whole core loop is usable in the browser end to end |
| 8 | [Integrations and admin](phases/additions/phase-08-integrations-admin.md) | Imrul | Ajoy reviews | 6 (rows 1–3, 6–8), 3 + shell PR (UI rows) | FR-NTF, FR-WHK (incl. extending the Phase 6 transaction), FR-KEY, FR-MCP, FR-ADM-2..4, S11–S13 | Signed webhook DELIVERED to the demo receiver; admin console works |
| 9 | [Observability and marketing site](phases/additions/phase-09-observability-marketing.md) | Imrul | Ajoy reviews | 3 (landing, legal, infra start now), 6 (metrics) | §18, FR-WEB, §8.6 | Grafana dashboard live through Compose; landing and legal pages reach Lighthouse ≥ 90 locally |
| 10 | [Polish and hardening](phases/additions/phase-10-polish-hardening.md) | Lead | **Ajoy:** core bug fixes, pattern diagrams | 8, 9 | §8.4–§8.5, §11.5, §14, §20 | All P0 and P1 items done except deployment; CI green |
| 11 | [Deployments and release](phases/release/phase-11-deployments.md) | Lead | **Ajoy:** prod smoke tests; Imrul reviews | 10 | §15.3 deploy jobs, §17, §20.1 item 10, §20.2 | Both public URLs serve the release SHA; golden flow passes on Render; demo rehearsed |

**Screens.** The PNGs in [`docs/product/mockups/`](../product/mockups/) are the final UI. Each screen is built exactly as its mockup, and that folder's [README](../product/mockups/README.md) holds the conventions and build notes.

## Dependency graph

```mermaid
flowchart LR
  P1[1 Foundation<br/>Lead] --> P2[2 Identity & access<br/>Ajoy]
  P2 --> P3[3 Workspace & API<br/>Ajoy]
  P2 --> P3F[3 Frontend foundation<br/>Lead]
  P3 --> P4[4 Safe fetch & extraction<br/>Ajoy]
  P4 --> P5[5 Monitoring & watches<br/>Ajoy]
  P4 --> P5D[5 Demo fixtures<br/>Imrul]
  P5 --> P6[6 Changes & impacts<br/>Ajoy]
  P5D --> P6
  P6 --> P7[7 Baseline screens<br/>Ajoy]
  P3F --> P7
  P6 --> P8[8 Integrations & admin<br/>Imrul]
  P6 --> P9[9 Observability & marketing<br/>Imrul]
  P3F --> P9
  P7 --> P10[10 Polish & hardening<br/>Lead]
  P8 --> P10
  P9 --> P10
  P10 --> P11[11 Deployments & release<br/>Lead]
```

Phases 8 and 9 may overlap Phase 7, because different people own them (PRD §21.3). Phase 9 marketing work starts only after the Phase 6 exit, to protect the core schedule (PRD §22).

## Calendar (PRD §21.3)

The full build fits in **2 weeks**. Exact dates follow the submission date (Q4).

| Week | Phases | Notes |
|---|---|---|
| 1 | 1 (done), 2, 3, 4, 5 | Ajoy on the core; Khalid built the Phase 3 frontend foundation and the mockups |
| 2 | 5, 6, 7 (Ajoy) in parallel with 8, 9 and the demo fixtures (Imrul), then 10 and 11 (Khalid) | Phase 11 starts at least 5 days before submission |

## Review rotation (PRD §21.4)

- Nobody approves their own work. Every PR needs ≥ 1 approval from another member.
- Phases 5–9: Ajoy and Imrul review each other. Ajoy's PRs go to Imrul, Imrul's PRs go to Ajoy. The author merges (squash) once the other has approved and CI is green.
- Phases 10–11: Imrul and Ajoy review the Lead.
- The Lead verifies everything against the mockups and the PRD in Phase 10.

## Collaboration minimums (PRD §21.4)

Tracked by the Lead at the end of each phase.

| Member | Merged PRs with code (≥ 5) | Reviews given (≥ 5) |
|---|---|---|
| Lead | | |
| Ajoy | | |
| Imrul | | |

Every PR states its phase and PRD IDs (see [README](README.md#traceability-conventions)).

## Deployment-timing safeguards (PRD §21.2 note, §19.3, §22)

Deploying in Phase 11 is a team choice. These keep the "App not deployed" automatic fail from ever being at risk:

- [ ] Phase 1: the production image is built and smoke-tested in the CI `docker` job on every PR.
- [ ] Phase 1: Render, Neon and GCP accounts exist; Q3 answered.
- [ ] §17 and [guides/deployment-runbook.md](guides/operations/deployment-runbook.md) hold the exact steps before Phase 11.
- [ ] Phase 11 starts **at least 5 days before submission**. The Lead puts this date on the board in Phase 1.
- [ ] An optional one-off smoke deploy is allowed at any earlier point (for example after Phase 6).
- [ ] Re-verify free-tier terms (§17.1) at the start of every phase (PRD §22).

## Scope-cut order (PRD §21.5)

If behind schedule, cut in this order and record each cut in the affected issue:

1. MCP write tools (P2), then MCP read tools (keep API keys).
2. Heavy marketing animations and in-app Magic UI accents (the landing page stays, static but polished).
3. Dependency Map graph (keep the table view).
4. Overview charts (keep the stat tiles).
5. Webhook test ping and redelivery.

**Never cut:** RBAC, Render auto-deploy, CI/CD, Docker and Compose, tests ≥ 20/10, the core loop (monitor → diff → dependency → impact → review → webhook), README, Prometheus/Grafana, and the RSS adapter.

## Test-ID ownership tracker (PRD §14)

"Phase" is where the test is written (PRD §21.2). Test class names follow [guides/testing.md](guides/engineering/testing.md).

| ID | Class | Phase | Owner | Note |
|---|---|---|---|---|
| U1, U2, U3 | `AuthServiceTest` | 2 | Ajoy | |
| U4 | — | 3 | Ajoy | Trimmed from the showcase suite |
| U5 | — | 3 | Ajoy | Trimmed from the showcase suite |
| U6 | `ProjectServiceTest` | 3 | Ajoy | |
| U7 | `ProjectServiceTest` | 5 | Ajoy | Archive pauses watches once watches exist |
| U8 | `AccessPolicyTest` | 2 | Ajoy | |
| U9, U10 | — | 5 | Ajoy | Trimmed from the showcase suite |
| U11 | — | 4 | Ajoy | Trimmed from the showcase suite |
| U12, U13 | `SafeFetchProxyTest`, `GlobalFetchLimitsTest` | 4 | Ajoy | Proxy + Singleton evidence |
| U14 | `SourceAdapterFactoryTest` | 4 | Ajoy | Factory |
| U15 | `HtmlPageAdapterTest` | 4 | Ajoy | Adapter |
| U16 | `RssFeedAdapterTest` | 4 | Ajoy | Adapter |
| U17, U18 | — | 5 | Ajoy | Trimmed from the showcase suite |
| U19, U20 | — | 6 | Ajoy | Trimmed from the showcase suite |
| U21, U22, U23 | `ImpactServiceTest` | 6 | Ajoy | |
| U24 | — | 6 | Ajoy | Trimmed from the showcase suite |
| U25 | — | 8 | Imrul | Trimmed from the showcase suite |
| U26 | — | 8 | Imrul | Trimmed from the showcase suite |
| U27 | `NotificationDispatcherTest` | 8 | Imrul | Bridge |
| U28 | `ExtractionRuleSetPoolTest` | 4 | Ajoy | Flyweight |
| U29 | — | 8 | Imrul | Trimmed from the showcase suite |
| U30 | — | 5 | Ajoy | Trimmed from the showcase suite |
| U31 | — | — | — | Removed for the lab version. |
| I1 | `AuthFlowIT` | 2 | Ajoy | |
| I2 | — | 2 | Ajoy | Trimmed from the showcase suite |
| I3 | — | 2 | Ajoy | Trimmed from the showcase suite |
| I4 | `RoleAccessIT` | 5 | Ajoy | |
| I5 | `AdminAccessIT` | 2 | Ajoy | Uses the FR-ADM-1 users API |
| I6 | `TenantIsolationIT` | 6 | Ajoy | Project case |
| I7 | `ProjectCrudIT` | 3 | Ajoy | |
| I8 | — | 5 | Ajoy | Trimmed from the showcase suite |
| I9 | `GoldenFlowIT` | 6 | Ajoy | Detect, match and notify end to end |
| I10 | `DependencyCrudIT` | 6 | Ajoy | |
| I11 | — | 6 | Ajoy | Trimmed from the showcase suite |
| I12 | — | 8 | Imrul | Trimmed from the showcase suite |
| I13 | `SsrfBlockIT` | 5 | Ajoy | Watch create; preview case may be added |
| I14 | — | 8 | Imrul | Trimmed from the showcase suite |
| I15 | `ErrorEnvelopeIT` | 3 | Ajoy | |
| I16 | — | 5 | Ajoy | Trimmed from the showcase suite |
| I17 | — | — | — | Removed for the lab version. |

Totals: 30 unit IDs, 16 integration IDs (U31 and I17 are removed). The Lead audits counts in Phase 10 (targets 30 / 16, TST-R1/R2).

After Phase 10 the suite was trimmed to a showcase set for the course: 25 unit and 13 integration tests, above the minimum of 20 and 10. Rows marked "Trimmed" no longer have a test, and kept classes cover only their main case. `CsrfProtectionIT` and `IdentitySchemaIT` have no PRD ID.
