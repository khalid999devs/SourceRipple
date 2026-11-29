# SourceRipple UI mockups

These PNGs are the **final UI** for SourceRipple. Build every screen to match its mockup: layout, spacing, copy, states and role rules. Don't redesign while building. If something can't be built as shown, raise it in your PR instead of improvising.

The PRD (`docs/product/MASTER_PRD.md`) still defines behaviour. Where a mockup and the PRD disagree on *looks*, the mockup wins. Where they disagree on *behaviour or data*, the PRD wins.

## How to use them

- **Look at the PNG first**, then open its source in `screens/` to read exact spacing, class names and copy. The HTML is a reference, not production code: rebuild it with our React components (shadcn/ui on Radix) and Tailwind tokens.
- **Tokens:** `assets/tokens.css` holds the final Midnight values. They replace the starting values in PRD §8.3 and go into `frontend/src/styles/globals.css` one to one.
- **Components:** `assets/components.css` shows every shared component and its states (see `02-components.png`). Build each once in `frontend/src/components/ui/` and reuse it.
- **Icons:** the `data-lucide="…"` names map directly to `lucide-react` (`git-compare-arrows` → `GitCompareArrows`).
- **Data** in the mockups is the demo dataset from PRD Appendix A plus a few extra rows. Real screens show API data.

## Design rules

Every screen follows these. Reviewers reject PRs that break them.

1. **Calm by default.** Neutral ink surfaces. Colour only marks state:

   | Colour | Meaning |
   |---|---|
   | amber | new, or needs attention |
   | rose | failed or removed |
   | emerald | healthy, added, resolved |
   | sky | investigating |
   | zinc | dismissed or neutral |
   | orange, dashed | uncertain |

   Ripple Cyan is only for the primary action, focus, links and the brand.
2. **Evidence first.** Wherever a change or impact appears, show the changed text.
3. **One primary button per view.** Destructive actions are never primary and always confirm.
4. **Clean.**
   - One level of containment: no cards inside cards.
   - Hairlines over boxes.
   - At most three badges or chips in a row.
   - No keyboard chips inside buttons.
   - Never repeat information that is already visible.
5. **No decoration for its own sake.**
   - No eyebrow labels, icon tiles, gradient text, emoji or hype copy.
   - The cyan → violet gradient is only for the logo and one hero accent.
6. **Type.** Geist for interface text. Geist Mono for IDs, URLs, section keys, versions, numbers and times.
7. **Accessibility (WCAG 2.1 AA).**
   - All text tokens pass contrast.
   - Status is never shown by colour alone.
   - A visible focus ring (`0 0 0 3px` cyan at 10% plus a cyan border).
   - Inputs have visible labels.
   - Phone tap targets are at least 44 px.
   - Icon-only buttons have an `aria-label`.
   - Motion respects `prefers-reduced-motion`.

## App shell decisions

These update PRD §8.4:

- **Sidebar.** The organization switcher sits top-left, with the ripple mark. The bottom of the sidebar holds Notifications, Settings and the user menu. The user row shows the person's roles, e.g. "MAINTAINER · ADMIN".
- **GitHub link.** It lives on the public marketing nav, with the star count. Inside the app it is only an item in the user menu (Profile · Docs · GitHub · Log out).
- **Top bar.**
  - Top-level pages show the project switcher; the sidebar already shows where you are.
  - Deep pages (project, source, change) show short breadcrumbs instead.
  - The ⌘K search sits in the centre.
  - New watch shows for MAINTAINER only, as a secondary button, so each page keeps its own single primary action.
- **Detail sheets.** Detail opens in a right sheet and the URL gets `?selected=<id>`.
- **Phones.** Below 720 px the sidebar becomes a top bar with search and a menu button. The menu button opens the sidebar as a left drawer (300 px, dimmed backdrop, close button, 44 px rows). On marketing pages it opens a full-height menu sheet with the links, GitHub and the two calls to action at the bottom.

## Conventions

### Labels
- **Status badges** stay mono caps: NEW, INVESTIGATING, RESOLVED, DISMISSED, MODIFIED, ADDED, REMOVED, ACTIVE, PAUSED, ERROR, DELIVERED, RETRYING, FAILED, UNCERTAIN.
- **Run outcomes** use badges CHANGED (amber), NO CHANGE (zinc; covers 304 and same-hash 200) and FAILED (rose). Never NOT_MODIFIED or FAILED_RETRYABLE.
- **CHECKING** is sky, never cyan.
- **Tags** (types and metadata) use plain words, not enum spelling: "Whole page", "Sections · 1", "Service", "Code component", "HTML", "RSS", "v12".
- **Confidence** shows only when UNCERTAIN (dashed orange badge). Never show a MATCHED tag.
- "Baseline ready", not "BASELINE READY".
- **Cyan** is only for the primary button, focus, links, the active nav and the brand. Owner is a zinc tag. Info callouts use `alert-sky`.

### Formats and wording
- **Times.** Lists show relative mono times with "ago" ("2h ago", "15m ago"). Detail pages and tooltips show "29 Nov 2026, 07:42 UTC". No other date formats.
- **Card links** to a full list read "View all" with an arrow-right icon, always the same. Use "Open change" / "Open in Inbox" only when going to one specific object.
- **One pager:** "1–20 of 48" with ‹ › secondary small icon buttons, bottom right of the table card.
- **Empty value:** "—" (mono, subtle).
- **Remove filler subtitles.** A page subtitle exists only if it carries data, e.g. "3 open · 2 new". No "Sorted by…", "Each row shows…" or "You can add more later".

### Layout patterns
- **Page header:**
  - Title 22/600. At most one subtitle line, muted 13–14.
  - Actions on the right, bottom-aligned with the title block, at most one primary (cyan) per view.
  - 24px gap below the header.
- **Filters row:**
  - 32px search input with no visible label (use `aria-label`), then 32px pill chips: dashed when unset, solid "Label: value" when set.
  - Optional count on the right, mono 12.
  - 16px gap to the content.
- **Table:**
  - Bordered card; 36px mono 11px uppercase headers; 48px rows; 16px cell padding.
  - Numbers right-aligned with `font-variant-numeric: tabular-nums` (header too).
  - Row actions in a ⋯ menu.
  - The pager as above, inside the card footer.
- **Sheet:**
  - Head padding 18px 20px: title 15/600 with the status badge inline before it, one meta line, and icon buttons (↑ ↓ ×) on the right.
  - Body padding 20px, section headings 13/600, 20px between sections.
  - The footer is present whenever there are actions: ghost or destructive on the left (aligned to the body text edge: a leading ghost gets `margin-left:-12px`), secondary then primary on the right, primary last.
- **Stats:** one unboxed strip. A single bordered card split by 1px vertical dividers; each cell has a label (muted 12) and a value (mono 24–28).
  - Attention values may be amber or rose text.
  - No corner icons, no colored card borders, no per-tile cards.
  - Sparklines, if used (Overview only, per PRD), are tiny and inline under the value.
- **Cards:** head padding 14px 16px, body 16px. **16px gap between sibling cards, 24px between page sections.**
- **Containment:** never cards inside cards. At most 3 badges or tags per row.
- **Tabs:** one spec (`.tabs` from components.css), no icons in tabs, the same 24px gap above as below the page header.
- **No baked hover states** in mockups, except where the screen is demonstrating a menu.

## Screens

| PNG | Screen | PRD | Built in |
|---|---|---|---|
| `foundations/01-foundations.png` | Principles, colour, type, space, logo, icons, layout | §8.1–§8.3 | everyone |
| `foundations/02-components.png` | Buttons, inputs, marks, navigation, table, feedback, overlays, evidence, the seven data-view states | §8.4 | everyone |
| `foundations/03-app-drawer-phone.png` | App navigation drawer on a phone | §8.4 | Phase 7 |
| `workspace/10-overview.png` | Overview: stats, the latest change with the projects it reaches, recent changes, source health over 14 days | S4 | Phase 7 |
| `workspace/10a-overview-phone.png` | Overview on a phone | S4 | Phase 7 |
| `workspace/11-onboarding.png` | Onboarding, step 2 of 3 (MAINTAINER) | S3 | Phase 7 |
| `workspace/11a-onboarding-reviewer.png` | Onboarding for a REVIEWER without an organization | S3 | Phase 7 |
| `workspace/12-projects.png` | Projects list | S5 | Phase 7 |
| `workspace/13-project-detail.png` | Project detail, Watches tab with a row menu open | S5 | Phase 7 |
| `monitoring/20-new-watch-preview.png` | New watch, step 1: URL and live preview | S6 | Phase 7 |
| `monitoring/21-new-watch-sections.png` | New watch, step 2: whole page or sections | S6 | Phase 7 |
| `monitoring/22-new-watch-done.png` | New watch, step 3: schedule and baseline result | S6 | Phase 7 |
| `monitoring/23-source-detail.png` | Source detail: runs, versions, sections | S7 | Phase 7 |
| `monitoring/30-changes.png` | Change history | S8 | Phase 7 |
| `monitoring/31-change-detail.png` | Change detail: sections, split diff, affected dependencies | S8 | Phase 7 |
| `impacts/32-dependency-map.png` | Dependency Map, table view | S9 | Phase 7 |
| `impacts/32a-dependency-graph.png` | Dependency Map, graph view | S9 (P1) | Phase 10 |
| `impacts/33-impact-inbox.png` | Impact Inbox with the impact sheet open | S10 | Phase 7 |
| `impacts/33a-impact-inbox-phone.png` | Impact Inbox on a phone | S10 | Phase 7 |
| `platform/40-webhooks.png` | Integrations › Webhooks: endpoints, delivery log, payload sheet | S11 | Phase 8 |
| `platform/41-api-keys.png` | Integrations › API keys with the reveal-once dialog | S11 | Phase 8 |
| `platform/42-mcp.png` | Integrations › MCP: endpoint, client config, tools | S11 | Phase 8 |
| `platform/43-notifications.png` | Notifications popover | S12 | Phase 8 |
| `platform/44-admin-users.png` | Admin › Users | S13 | Phase 8 |
| `platform/45-admin-demo.png` | Admin › Demo: fixture switch and receiver events | S13 | Phase 8 |
| `account/50-login.png` | Log in | S2 | Phase 3 (restyle) |
| `account/51-register.png` | Register with the role choice | S2 | Phase 3 (restyle) |
| `account/52-settings.png` | Settings › Members | S14 | Phase 7 |
| `account/53-command-palette.png` | ⌘K command palette | §8.4 | Phase 10 |
| `account/54-system-pages.png` | 404, 403, 500 and the offline banner | S15 | Phase 3 (restyle) |
| `marketing/60-landing.png` | Landing page | S1 | Phase 9 |
| `marketing/60a-landing-phone.png` | Landing page on a phone | S1 | Phase 9 |
| `marketing/60b-landing-menu-phone.png` | Marketing menu sheet on a phone | S1 | Phase 9 |
| `marketing/61-legal.png` | Privacy (legal page layout) | S17 | Phase 9 |

The Phase 3 screens already exist in code. They get restyled to these mockups in the PR that adopts the tokens.

## Product decisions shown here

- **No self-hosting pitch.** The code is open source (Apache-2.0), but we don't market self-hosting.
- **No pricing in the lab version.** There is no pricing page, pricing section, plan list or waitlist.
- **No live demo in the lab version.** There is no demo login, demo reset or "Try the live demo" button. The only marketing call to action is "Get started". The seeded demo accounts sign in with their passwords. `frontend/src/marketing/plans.ts`, the waitlist endpoint and PRD §8.6 pricing move out of scope.
- **Impact confidence** is `MATCHED` or `UNCERTAIN` (FR-IMP-1). There is no HIGH/LOW scale.
- **Webhook signature headers** follow the PRD: `X-SR-Timestamp` plus `X-SR-Signature: v1=…`.

## Build notes

### Interactions a PNG can't show

- **Rows and sheets.**
  - Hovering a row lifts it.
  - Clicking a row opens its sheet and sets `?selected=<id>` (Changes, Inbox, delivery log).
  - The Inbox sheet is docked, so triage continues. The delivery sheet and the API-key dialog are modal.
- **Inbox keyboard.**
  - `j`/`k` move the focus ring.
  - `e`, `r`, `d` act on the focused row. `d` focuses the note, which is required to dismiss.
  - `?` opens the shortcut sheet.
- **Diff and graph.**
  - Change detail switches Split/Unified (Unified on phones).
  - Selecting another section swaps the diff.
  - Clicking a graph node opens its sheet.
- **Copy and time.**
  - Copy buttons show a "Copied" toast.
  - Relative times have the exact UTC time in a tooltip.
- **Progress.**
  - New watch shows a skeleton while the preview loads.
  - Check now shows inline progress, then the outcome.
  - RETRYING deliveries pulse; the pulse is off under reduced motion.
- **API-key dialog.** Done unlocks only after "I've stored this key" is ticked, and the key is never shown again.

### Data the screens need that the API may not have yet

Check each against PRD §10 before building. If it's missing, add it to the API in the same phase, or simplify the screen and note it in the PR. Never fake it.

- **Changes:**
  - an org-wide changes list (today it's per project);
  - per-row impact counts by status;
  - an "ignored by extraction" note on a change;
  - changed-section counts per version.
- **New watch preview:** fetch time, size and per-section character counts.
- **Source detail:** the projects sharing a source.
- **Dependency Map:** a per-dependency open-impact count and a graph endpoint (P1).
- **Impact history:** status changes as a timeline, not only the last reviewer.
- **Webhooks:** the next retry time and consecutive failures per endpoint.
- **Admin:** the last fixture switch (who and when), receiver verification reasons, and an impacts stat.

### Accessibility per screen

- **Onboarding.** The stepper uses `aria-current="step"`. Tab order is fields, then Back, then Create.
- **Tabs and toggles.** Project tabs and the Split/Unified toggle use `role="tablist"`.
- **Menus.** Row ⋯ buttons are menu buttons with arrow-key menus.
- **Sheets and dialogs.** These are `role="dialog"`, trap focus and close on Esc.
  - The new-watch result uses `role="status"`.
  - The notifications popover is a dialog with a title.
- **Inbox.** The list is a `listbox`, the focused row shows the focus ring, and the dismiss note has a visible label.
- **Diff.** It marks lines with −/+ as well as colour. The change detail section list is a `listbox`.
- **Command palette.** It uses `combobox` + `listbox`, and the active item is marked by more than colour.
- **Graph.** The Table view is its accessible alternative.
- **Icon-only buttons** need an `aria-label`: ⋯ menus, close, sheet up/down, copy icons, zoom controls and the phone menu.

### Landing page

- **Sections, in order:** hero with the live Inbox in a browser frame, the kinds of pages it watches, "Not every change matters" (generic alert next to a SourceRipple impact), How it works in four steps, the feature bento, webhooks and MCP, open source, questions, and the closing call to action.
- **Background geometry** is static SVG: rings around the top edge of the product frame, one dotted ring, one tick ring and a few brighter arcs, faded out with a radial mask. The three labelled nodes are the only text in it, and they are hidden on phones. Nothing animates except the optional fade-in on scroll (respect reduced motion).
- **The hero shot** is the real Inbox screen, not a drawing. On phones it switches to the phone Inbox in a device frame.
- **Code panels** scroll sideways on phones, with a fade on the right edge.

## Re-render

```bash
cd docs/product/mockups
npm install
node render.mjs            # everything
node render.mjs inbox      # only ids containing "inbox"
```

`render.mjs` uses Playwright: desktop at 1×, phones (< 720 px) emulated at 2×. Edit a screen's HTML in `screens/`, re-render, and commit the HTML and PNG together.
