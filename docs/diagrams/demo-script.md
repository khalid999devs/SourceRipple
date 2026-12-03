# Demo script (15 minutes)

The order and timings follow PRD §20.2. Each segment names who presents it and the exact clicks, so a rehearsal can be timed against this page. The owners are a proposal; swap them at the first rehearsal and record the change below.

Preparation (T-24 h and T-15 min) is in the [demo-day runbook](../development/guides/operations/deployment-runbook.md#demo-day-runbook). Accounts are listed in [local setup](../development/guides/operations/local-setup-and-environments.md#demo-accounts-and-demo-kit-fr-demo). Passwords come from the deployment's environment and never appear on screen.

**Screens to have open before 0:00**

| Window | Profile | Page |
|---|---|---|
| 1 | Maintainer (`maintainer@demo.local`) | Render URL `/`, landing page |
| 2 | Reviewer (`reviewer@demo.local`) | Render URL `/app/impacts`, DevTools open on the Network tab |
| 3 | Admin | Render URL `/app/admin`, Demo tab |
| 4 | none | GitHub: the repository, the Actions tab, the failing-then-fixed PR |
| 5 | Terminal | Repository root, local Compose running |
| 6 | none | Grafana on `localhost:3000`, SourceRipple dashboard, last 15 minutes |

## 0:00–1:00 · Problem and pitch · Khalid
Present on the live landing page (window 1), scrolling slowly.
1. Hero: one sentence on the problem. A vendor quietly edits a docs page, and nobody knows which of their projects it breaks.
2. "How it works": watch, compare, flag.
3. Developer section: REST API, signed webhooks, the MCP endpoint for agents.
4. Open-source section and the GitHub star count.

## 1:00–2:00 · Architecture · Khalid
1. README architecture diagram: the modular monolith (identity, workspace, source, content, diff, monitor, impact, notify, integration, admin).
2. Execution model: Render runs an internal loop and also receives a GitHub cron tick every three hours. Cloud Run only gets CPU during a request, so Cloud Scheduler sends the tick.
3. Stack in one line: Spring Boot 4, PostgreSQL, React 19 with Vite and Tailwind, Docker, GitHub Actions.

## 2:00–6:30 · Golden flow live on Render · Ajoy
Window 1, signed in as the maintainer.
1. Click **Open dashboard**. Demo Org has three projects: E-commerce, Mobile Checkout and Fitness App. Press **⌘K** once to show the command palette, then Esc.
2. Open the payments watch: the baseline version is present and the last run is UNCHANGED.
3. Window 3 (admin): Demo tab → fixture **v2**.
4. Window 1: **Check now**. The run row shows **CHANGED**.
5. Open the change. Diff `customer_id → customer_reference`; the footer counts as ignored noise. Toggle split and unified once.
6. **Impacts**: **2 NEW** (payment-service, checkout-module). Filter by Fitness App and show **0**.
7. **Dependencies** → **Graph**: the payments section fans out to both dependencies, and the live edges are amber.
8. **Integrations** → E-commerce webhook → delivery log shows **DELIVERED**. Window 3: Demo tab → receiver events show **signature valid**.

If **Check now** takes more than 10 seconds, say so out loud and carry on. Cold starts are covered in the runbook.

## 6:30–8:00 · Roles · Ajoy
1. Window 2 (reviewer): open one of the two NEW impacts. Press **r** to resolve, type a note, then save. The keyboard triage keys are on the `?` sheet.
2. The top bar has no **New watch** button for the reviewer.
3. Open the payments watch as the reviewer. In the DevTools console, try to delete it:
   `fetch('/api/v1/watches/' + location.pathname.split('/').pop(), {method: 'DELETE', headers: {'X-XSRF-TOKEN': decodeURIComponent(document.cookie.match(/XSRF-TOKEN=([^;]+)/)[1])}}).then(r => r.status)` → **403**, and the watch is still there.
4. Window 3 (admin): the Users tab shows roles, and the Monitor runs tab lists the run from step 4 of the golden flow.
5. Window 2: open `/app/admin` as the reviewer and get the forbidden page. Then in the console, `fetch('/api/v1/admin/monitor-runs').then(r => r.status)` → **403**.

## 8:00–9:00 · Patterns and errors · Ajoy
1. Open [docs/diagrams](README.md) and show one class diagram (Proxy is the clearest), then the table of all six with their tests.
2. Window 1: **New watch** with `http://127.0.0.1/` → the error envelope with code `SOURCE_FETCH_BLOCKED` and a request ID.

## 9:00–11:00 · Git and CI/CD · Khalid
1. Settings → Branches: `main` and `develop` are protected (PR required, checks required, no force push).
2. A reviewed PR with an approval and the squash merge.
3. An Actions run on `develop`: the job summary shows the unit and integration test counts.
4. The failing-then-fixed PR: the red run fails on `GoldenFlowIT`, and the next run is green. Both links are in the README testing section.
5. The `deploy-render` job log on `main`: the SHA it waited for matches `/actuator/info` on the Render URL.

## 11:00–12:00 · Docker · Imrul
Window 5.
1. `docker compose ps` lists db, app, prometheus and grafana, all healthy.
2. `.env.example`: every secret is a placeholder, and the real `.env` is git-ignored.

## 12:00–13:30 · Bonus · Imrul, then Khalid
1. Window 6 (Imrul): the Grafana dashboard moves with the traffic from the T-15 min local golden flow (checks, changes, impacts, webhook deliveries).
2. Khalid: the Cloud Run URL, then `/actuator/info` showing the same release SHA as Render.

## 13:30–15:00 · Q&A buffer · Imrul
Optional: an MCP client calls `sourceripple_get_change` with the change ID from step 5 of the golden flow and returns the same sections and impacts the UI showed.

## Reset after the demo
Window 3: fixture back to **v1**, so the next run starts from the baseline.

## Rehearsal notes

| Date | Who | Length | What went wrong | Change made |
|---|---|---|---|---|
| | | | | |
| | | | | |
