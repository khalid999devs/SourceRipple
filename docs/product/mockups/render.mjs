import { chromium } from "playwright";
import { mkdirSync } from "node:fs";
import path from "node:path";
import { fileURLToPath, pathToFileURL } from "node:url";

const here = path.dirname(fileURLToPath(import.meta.url));

const DESKTOP = [1440, 900];
const PHONE = [390, 844];

const MOCKS = [
  ["foundations/01-foundations", "foundations/foundations.html", [1440, 2620]],
  ["foundations/02-components", "foundations/components.html", [1440, 2560]],
  ["foundations/03-app-drawer-phone", "workspace/overview.html?menu=1", PHONE],

  ["workspace/10-overview", "workspace/overview.html", [1440, 940]],
  ["workspace/10a-overview-phone", "workspace/overview.html", [390, 1590]],
  ["workspace/11-onboarding", "workspace/onboarding.html", DESKTOP],
  ["workspace/11a-onboarding-reviewer", "workspace/onboarding.html?role=reviewer", DESKTOP],
  ["workspace/12-projects", "workspace/projects.html", DESKTOP],
  ["workspace/13-project-detail", "workspace/project.html", DESKTOP],

  ["monitoring/20-new-watch-preview", "monitoring/new-watch.html?step=1", DESKTOP],
  ["monitoring/21-new-watch-sections", "monitoring/new-watch.html?step=2", DESKTOP],
  ["monitoring/22-new-watch-done", "monitoring/new-watch.html?step=3", DESKTOP],
  ["monitoring/23-source-detail", "monitoring/source.html", [1440, 1000]],
  ["monitoring/30-changes", "monitoring/changes.html", DESKTOP],
  ["monitoring/31-change-detail", "monitoring/change.html", DESKTOP],

  ["impacts/32-dependency-map", "impacts/dependencies.html", DESKTOP],
  ["impacts/32a-dependency-graph", "impacts/dependencies.html?view=graph", DESKTOP],
  ["impacts/33-impact-inbox", "impacts/inbox.html", DESKTOP],
  ["impacts/33a-impact-inbox-phone", "impacts/inbox.html?phone=1", PHONE],

  ["platform/40-webhooks", "platform/integrations.html?tab=webhooks", [1440, 1000]],
  ["platform/41-api-keys", "platform/integrations.html?tab=keys", DESKTOP],
  ["platform/42-mcp", "platform/integrations.html?tab=mcp", DESKTOP],
  ["platform/43-notifications", "platform/notifications.html", DESKTOP],
  ["platform/44-admin-users", "platform/admin.html?tab=users", DESKTOP],
  ["platform/45-admin-demo", "platform/admin.html?tab=demo", DESKTOP],

  ["account/50-login", "account/auth.html?mode=login", DESKTOP],
  ["account/51-register", "account/auth.html?mode=register", DESKTOP],
  ["account/52-settings", "account/settings.html", DESKTOP],
  ["account/53-command-palette", "account/palette.html", DESKTOP],
  ["account/54-system-pages", "account/system.html", [1440, 1000]],

  ["marketing/60-landing", "marketing/landing.html", [1440, 6944]],
  ["marketing/60a-landing-phone", "marketing/landing.html", [390, 10624]],
  ["marketing/60b-landing-menu-phone", "marketing/landing.html?menu=1", PHONE],
  ["marketing/61-legal", "marketing/legal.html", DESKTOP],
];

const only = process.argv[2];
const browser = await chromium.launch();

for (const [id, file, [width, height]] of MOCKS) {
  if (only && !id.includes(only)) continue;

  const [page, query] = file.split("?");
  const out = path.join(here, "png", `${id}.png`);
  mkdirSync(path.dirname(out), { recursive: true });

  const phone = width < 720;
  const context = await browser.newContext({
    viewport: { width, height },
    deviceScaleFactor: phone ? 2 : 1,
    isMobile: phone,
    hasTouch: phone,
  });
  const tab = await context.newPage();
  const url = pathToFileURL(path.join(here, "screens", page)).href + (query ? `?${query}` : "");

  await tab.goto(url, { waitUntil: "load" });
  await tab.evaluate(() => document.fonts.ready);
  await tab.screenshot({ path: out });
  await context.close();

  console.log(`${id}.png`);
}

await browser.close();
