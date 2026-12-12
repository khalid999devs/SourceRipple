#!/usr/bin/env node
// Draws the architecture map shown in the README, once for GitHub's light theme and once for its dark theme.
// Run from the repository root after changing the layers below:
//   node scripts/architecture-map.mjs
import { mkdirSync, writeFileSync } from 'node:fs';

const OUT = 'docs/media';

// The app's own colours, from frontend/src/styles/globals.css.
const THEMES = {
  light: {
    bg: '#f7f7f8', border: '#e2e2e7', panel: '#ffffff', panelLine: '#d6d6dc', chip: '#f2f2f4',
    chipLine: '#e2e2e7', ink: '#17181b', muted: '#555960', line: '#8a8e96', accent: '#5055de',
    accentInk: '#4448d0', step: '#f1f1fd', stepLine: '#c8caf4', outside: '#ffffff',
  },
  dark: {
    bg: '#08090a', border: '#1d1e21', panel: '#0f1011', panelLine: '#2a2b2f', chip: '#161718',
    chipLine: '#25262a', ink: '#f7f8f8', muted: '#8a8f98', line: '#62666e', accent: '#7d81f5',
    accentInk: '#aeacff', step: '#14152a', stepLine: '#363870', outside: '#0b0c0d',
  },
};

// Who calls the container, top to bottom. `row` is the security chain each one enters.
const CALLERS = [
  { title: 'Browser', lines: ['React 19 SPA, served', 'by this container'], row: 0 },
  { title: 'Prometheus', lines: ['Scrapes metrics every', '15 s for Grafana'], row: 1 },
  { title: 'Scheduler tick', lines: ['Every 3 h from GitHub', 'Actions, hourly from', 'Cloud Scheduler'], row: 2 },
];

const CHAINS = [
  ['App', 'session cookie, CSRF'],
  ['Metrics', 'Basic auth'],
  ['Tick', 'shared token'],
  ['Demo receiver', 'demo mode only'],
];

// Controller, then the service it calls. Two per row.
const FEATURES = [
  ['Auth', 'AuthService'], ['Organizations', 'OrganizationService'],
  ['Members', 'MembershipService'], ['Projects', 'ProjectService'],
  ['Dependencies', 'DependencyService'], ['Watches', 'WatchService'],
  ['Changes', 'ChangeService'], ['Impacts', 'ImpactService'],
  ['Notifications', 'NotificationService'], ['Webhooks', 'WebhookService'],
  ['Admin', 'AdminUserService'], ['Demo kit', 'DemoFixtureService'],
];

// One check, in order. `out` sends the step to a box outside the container.
const STEPS = [
  ['Claim', 'MonitorScheduler', 'Leases each due source'],
  ['Fetch', 'SafeFetchProxy', 'SSRF guard, robots, size caps', 'pages'],
  ['Extract', 'SourceAdapterFactory', 'HTML or RSS into sections'],
  ['Diff', 'ChangeDetectionService', 'Hash, then section diff'],
  ['Ripple', 'ImpactService', 'Flags dependent sections'],
  ['Notify', 'NotificationDispatcher', 'Inbox and webhook outbox'],
  ['Deliver', 'WebhookDeliveryService', 'HMAC signed, with retries', 'receivers'],
];

const OUTSIDE = {
  pages: { title: 'Public pages', lines: ['HTML pages and RSS', 'feeds, fetched with', 'ETag and robots.txt'], label: 'GET' },
  receivers: { title: 'Webhook receivers', lines: ['One signed POST per', 'change, retried up to', 'five times'], label: 'POST' },
};

const DATABASE = ['PostgreSQL 17', '21 tables from Flyway V1 to V9 · Render Postgres, Neon or Compose'];

// Layout, in viewBox units.
const W = 1100;
const H = 1078;
const left = { x: 28, w: 188 };
const box = { x: 244, w: 616, y: 124, h: 926 };
const laneA = { x: 260, w: 316 };
const laneB = { x: 596, w: 248 };
const right = { x: 888, w: 184 };
const chainTop = 214, chainH = 30, chainGap = 6;
const chipTop = 426, chipH = 46, chipGap = 8, chipW = (laneA.w - chipGap) / 2;
const policy = { y: 782, h: 52 };
const repos = { y: 866, h: 40 };
const pill = { y: 214, h: 36 };
const stepTop = 276, stepH = 68, stepGap = 25;
const db = { y: 952, h: 76 };
const font = "Inter, ui-sans-serif, -apple-system, BlinkMacSystemFont, 'Segoe UI', Helvetica, Arial, sans-serif";

const esc = (s) => String(s).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');
const mid = (y, h) => y + h / 2;
const stepY = (i) => stepTop + i * (stepH + stepGap);
const chainY = (i) => chainTop + i * (chainH + chainGap);
const callerH = (c) => 38 + c.lines.length * 18;
const outsideH = (o) => 38 + o.lines.length * 18;

function draw(t) {
  const out = [];
  const add = (s) => out.push(s);
  const text = (x, y, s, size, fill, extra = '') =>
    add(`<text x="${x}" y="${y}" font-size="${size}" fill="${fill}"${extra}>${esc(s)}</text>`);
  const rect = (x, y, w, h, fill, stroke, extra = '', r = 10) =>
    add(`<rect x="${x}" y="${y}" width="${w}" height="${h}" rx="${r}" fill="${fill}" stroke="${stroke}"${extra}/>`);
  const path = (d, cls = 'line', marker = 'a') =>
    add(`<path d="${d}" class="${cls}" marker-end="url(#${marker})"/>`);
  const card = (x, y, w, c) => {
    const h = 38 + c.lines.length * 18;
    rect(x, y, w, h, t.outside, t.line, ' stroke-dasharray="4 4"');
    text(x + 14, y + 25, c.title, 15, t.ink, ' font-weight="600"');
    c.lines.forEach((l, i) => text(x + 14, y + 45 + i * 18, l, 13, t.muted));
    return h;
  };

  add(`<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ${W} ${H}" width="${W}" height="${H}" font-family="${font}" role="img" aria-labelledby="t d">`);
  add('<title id="t">SourceRipple architecture</title>');
  add('<desc id="d">A browser, Prometheus and a scheduler tick enter one Spring Boot container through Spring Security filter chains. '
    + 'Requests pass through twelve controllers and their services, AccessPolicy and the JPA repositories. The monitor engine claims a due source, '
    + 'fetches the public page, extracts sections, diffs them, flags impacts, notifies and delivers signed webhooks. Everything is stored in PostgreSQL 17.</desc>');
  add(`<style>
    .line{fill:none;stroke:${t.line};stroke-width:1.5}
    .flow{fill:none;stroke:${t.accent};stroke-width:2;stroke-dasharray:5 5;animation:run 1s linear infinite}
    @keyframes run{to{stroke-dashoffset:-10}}
    @media (prefers-reduced-motion:reduce){.flow{animation:none}}
  </style>`);
  add(`<defs>
    <marker id="a" viewBox="0 0 8 8" refX="7" refY="4" markerWidth="8" markerHeight="8" markerUnits="userSpaceOnUse" orient="auto"><path d="M0,0 L8,4 L0,8 z" fill="${t.line}"/></marker>
    <marker id="f" viewBox="0 0 8 8" refX="7" refY="4" markerWidth="9" markerHeight="9" markerUnits="userSpaceOnUse" orient="auto"><path d="M0,0 L8,4 L0,8 z" fill="${t.accent}"/></marker>
  </defs>`);

  // Ground and heading.
  add(`<rect x="0.5" y="0.5" width="${W - 1}" height="${H - 1}" rx="16" fill="${t.bg}" stroke="${t.border}"/>`);
  text(28, 58, 'SourceRipple architecture', 28, t.ink, ' font-weight="600"');
  text(28, 88, 'One Spring Boot container serves the API, the React app and the monitor engine. PostgreSQL holds all of the state.', 16, t.muted);

  // The container.
  add(`<rect x="${box.x}" y="${box.y}" width="${box.w}" height="${box.h}" rx="14" fill="${t.panel}" stroke="${t.panelLine}"/>`);
  text(laneA.x, 162, 'SourceRipple container', 16, t.ink, ' font-weight="600"');
  text(laneB.x + laneB.w, 162, 'Spring Boot 4.1 · Java 21 · one image', 13, t.muted, ' text-anchor="end"');

  // Request lane: security chains.
  text(laneA.x, 202, 'Spring Security filter chains', 14, t.ink, ' font-weight="600"');
  CHAINS.forEach(([name, detail], i) => {
    const y = chainY(i);
    rect(laneA.x, y, laneA.w, chainH, t.chip, t.chipLine, '', 8);
    text(laneA.x + 12, y + 20, name, 13.5, t.ink, ' font-weight="600"');
    text(laneA.x + 118, y + 20, detail, 13, t.muted);
  });
  const chainsEnd = chainY(CHAINS.length - 1) + chainH;
  const cx = laneA.x + laneA.w / 2;
  path(`M${cx},${chainsEnd + 2} V${chipTop - 40}`);
  text(cx + 10, chainsEnd + 24, 'signed-in requests', 12.5, t.muted);

  // Request lane: controllers and the service each one calls.
  text(laneA.x, chipTop - 14, 'Controllers and the service each calls', 14, t.ink, ' font-weight="600"');
  FEATURES.forEach(([name, service], i) => {
    const x = laneA.x + (i % 2) * (chipW + chipGap);
    const y = chipTop + Math.floor(i / 2) * (chipH + chipGap);
    rect(x, y, chipW, chipH, t.chip, t.chipLine, '', 8);
    text(x + 10, y + 19, name, 13.5, t.ink, ' font-weight="600"');
    text(x + 10, y + 36, service, 12, t.muted);
  });
  const chipsEnd = chipTop + 6 * chipH + 5 * chipGap;
  path(`M${cx},${chipsEnd + 2} V${policy.y - 2}`);
  text(cx + 10, chipsEnd + 24, 'every read and write', 12.5, t.muted);

  rect(laneA.x, policy.y, laneA.w, policy.h, t.chip, t.chipLine, '', 8);
  text(laneA.x + 12, policy.y + 22, 'AccessPolicy', 14, t.ink, ' font-weight="600"');
  text(laneA.x + 12, policy.y + 40, 'organization membership first, then role', 13, t.muted);
  path(`M${cx},${policy.y + policy.h + 2} V${repos.y - 2}`);

  rect(laneA.x, repos.y, laneA.w, repos.h, t.chip, t.chipLine, '', 8);
  text(laneA.x + 12, repos.y + 25, '16 Spring Data JPA repositories', 13.5, t.ink, ' font-weight="600"');
  path(`M${cx},${repos.y + repos.h + 2} V${db.y - 4}`);

  // Monitor lane.
  const bx = laneB.x + laneB.w / 2;
  text(laneB.x, 202, 'Monitor engine', 14, t.ink, ' font-weight="600"');
  add(`<rect x="${laneB.x}" y="${pill.y}" width="${laneB.w}" height="${pill.h}" rx="18" fill="${t.step}" stroke="${t.stepLine}"/>`);
  text(bx, pill.y + 23, 'Loop every 60 s, or a tick', 13, t.accentInk, ' text-anchor="middle" font-weight="600"');
  path(`M${bx},${pill.y + pill.h + 2} V${stepTop - 3}`, 'flow', 'f');

  STEPS.forEach(([verb, cls, detail, target], i) => {
    const y = stepY(i);
    rect(laneB.x, y, laneB.w, stepH, t.step, t.stepLine);
    text(laneB.x + 14, y + 22, verb, 15, t.ink, ' font-weight="600"');
    text(laneB.x + 14, y + 40, cls, 13, t.accentInk, ' font-weight="600"');
    text(laneB.x + 14, y + 58, detail, 13, t.muted);
    if (i < STEPS.length - 1) path(`M${bx},${y + stepH + 2} V${stepY(i + 1) - 3}`, 'flow', 'f');
    if (target) {
      const o = OUTSIDE[target];
      const h = outsideH(o);
      const cy = mid(y, stepH);
      card(right.x, cy - h / 2, right.w, o);
      path(`M${laneB.x + laneB.w + 2},${cy} H${right.x - 3}`, 'flow', 'f');
      text((laneB.x + laneB.w + right.x) / 2, cy - 8, o.label, 12, t.muted, ' text-anchor="middle"');
    }
  });
  const stepsEnd = stepY(STEPS.length - 1) + stepH;
  path(`M${bx},${stepsEnd + 2} V${db.y - 4}`);
  text(bx + 10, stepsEnd + 30, 'stores each result', 12.5, t.muted);

  // Callers enter their own chain.
  let y = 200;
  CALLERS.forEach((c, i) => {
    const h = callerH(c);
    card(left.x, y, left.w, c);
    const from = mid(y, h);
    const to = mid(chainY(c.row), chainH);
    const bend = left.x + left.w + 10 + i * 11;
    path(`M${left.x + left.w},${from} H${bend} V${to} H${laneA.x - 3}`);
    y += h + 14;
  });

  // The tick also starts the monitor engine.
  const tickY = mid(chainY(2), chainH);
  path(`M${laneA.x + laneA.w},${tickY} H${laneA.x + laneA.w + 7} V${mid(pill.y, pill.h)} H${laneB.x - 3}`);

  // Check now runs the same pipeline from a request.
  const watches = FEATURES.findIndex(([name]) => name === 'Watches');
  const wy = chipTop + Math.floor(watches / 2) * (chipH + chipGap) + chipH / 2;
  const gx = laneA.x + laneA.w + 14;
  path(`M${laneA.x + laneA.w},${wy} H${gx} V${mid(stepTop, stepH)} H${laneB.x - 3}`);
  text(gx - 3, (wy + mid(stepTop, stepH)) / 2, 'Check now', 12, t.muted,
    ` text-anchor="middle" transform="rotate(-90 ${gx - 3} ${(wy + mid(stepTop, stepH)) / 2})"`);

  // PostgreSQL, drawn as a cylinder.
  const dx = laneA.x, dw = laneB.x + laneB.w - laneA.x, ry = 10;
  add(`<path d="M${dx},${db.y} V${db.y + db.h} A${dw / 2},${ry} 0 0 0 ${dx + dw},${db.y + db.h} V${db.y}" fill="${t.chip}" stroke="${t.chipLine}"/>`);
  add(`<ellipse cx="${dx + dw / 2}" cy="${db.y}" rx="${dw / 2}" ry="${ry}" fill="${t.chip}" stroke="${t.chipLine}"/>`);
  text(dx + dw / 2, db.y + 38, DATABASE[0], 16, t.ink, ' text-anchor="middle" font-weight="600"');
  text(dx + dw / 2, db.y + 60, DATABASE[1], 13, t.muted, ' text-anchor="middle"');

  add('</svg>');
  return out.join('\n') + '\n';
}

mkdirSync(OUT, { recursive: true });
for (const [name, theme] of Object.entries(THEMES)) {
  const file = `${OUT}/architecture-map-${name}.svg`;
  writeFileSync(file, draw(theme));
  console.log(`wrote ${file}`);
}
