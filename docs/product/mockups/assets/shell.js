let brandCount = 0;

function brand() {
  const id = `sr-g-${++brandCount}`;
  return `
<svg class="brand" viewBox="0 0 24 24" fill="none" aria-label="SourceRipple">
  <defs>
    <linearGradient id="${id}" x1="2" y1="2" x2="22" y2="22" gradientUnits="userSpaceOnUse">
      <stop stop-color="#2dcbe3" />
      <stop offset="1" stop-color="#8d7cf7" />
    </linearGradient>
  </defs>
  <circle cx="12" cy="12" r="2.6" fill="url(#${id})" />
  <circle cx="12" cy="12" r="6.2" stroke="url(#${id})" stroke-width="1.6" opacity="0.85" />
  <path d="M12 2.2a9.8 9.8 0 0 1 9.8 9.8" stroke="url(#${id})" stroke-width="1.6" stroke-linecap="round" opacity="0.5" />
  <path d="M12 21.8A9.8 9.8 0 0 1 2.2 12" stroke="url(#${id})" stroke-width="1.6" stroke-linecap="round" opacity="0.5" />
</svg>`;
}

const NAV = [
  { id: "overview", label: "Overview", icon: "layout-dashboard" },
  { id: "projects", label: "Projects", icon: "folder-kanban" },
  { id: "sources", label: "Sources", icon: "radar" },
  { id: "changes", label: "Changes", icon: "git-compare-arrows" },
  { id: "dependencies", label: "Dependency Map", icon: "waypoints" },
  { id: "inbox", label: "Impact Inbox", icon: "inbox", count: true },
  { id: "integrations", label: "Integrations", icon: "plug" },
];

function navItem(item, active, inboxCount) {
  const count = item.count && inboxCount ? `<span class="count">${inboxCount}</span>` : "";
  const state = item.id === active ? " is-active" : "";
  return `<a class="nav-item${state}"><i data-lucide="${item.icon}"></i><span>${item.label}</span>${count}</a>`;
}

function sidebar(opts) {
  const items = NAV.map((item) => navItem(item, opts.active, opts.inbox)).join("");
  const admin = opts.admin
    ? `<div class="nav-label section-label">Admin</div>${navItem({ id: "admin", label: "Admin", icon: "shield" }, opts.active)}`
    : "";
  const unread = opts.unread ? `<span class="notify-dot"></span>` : "";

  return `
  <aside class="sidebar">
    <div class="org-switch">
      ${brand()}
      <span class="org-name">${opts.org}</span>
      <i data-lucide="chevrons-up-down"></i>
    </div>
    <nav class="nav-group">${items}${admin}</nav>
    <div class="sidebar-foot">
      <a class="nav-item${opts.active === "notifications" ? " is-active" : ""}"><i data-lucide="bell"></i><span>Notifications</span>${unread}</a>
      <a class="nav-item${opts.active === "settings" ? " is-active" : ""}"><i data-lucide="settings"></i><span>Settings</span></a>
      <div class="user-row">
        <span class="avatar">${opts.initials}</span>
        <div class="who"><div class="name">${opts.user}</div><div class="role">${opts.roleLabel}</div></div>
        <i data-lucide="ellipsis" class="subtle"></i>
      </div>
    </div>
  </aside>`;
}

function crumbs(path) {
  const parts = path.split("|");
  return `<div class="crumbs">${parts
    .map((p, i) => (i === parts.length - 1 ? `<span class="here">${p}</span>` : `<span>${p}</span><i data-lucide="chevron-right"></i>`))
    .join("")}</div>`;
}

function topbar(opts) {
  const left = opts.crumbs
    ? crumbs(opts.crumbs)
    : `<div class="project-switch"><span class="dot"></span>${opts.project}<i data-lucide="chevron-down"></i></div>`;
  const action = opts.role === "REVIEWER"
    ? ""
    : `<a class="btn btn-secondary"><i data-lucide="plus"></i>New watch</a>`;

  return `
  <header class="topbar">
    <div class="topbar-left">${left}</div>
    <div class="search"><i data-lucide="search"></i>Search projects, sources, changes<span class="kbd">⌘K</span></div>
    <div class="topbar-right">${action}</div>
  </header>`;
}

function mount() {
  const body = document.body;
  const page = document.querySelector("[data-page]");
  if (!body.dataset.active || !page) return;

  const opts = {
    active: body.dataset.active,
    role: body.dataset.role || "MAINTAINER",
    roleLabel: body.dataset.role === "REVIEWER" ? "REVIEWER" : "MAINTAINER · ADMIN",
    admin: body.dataset.role !== "REVIEWER" && body.dataset.admin !== "0",
    org: body.dataset.org || "Demo Org",
    user: body.dataset.user || "Khalid",
    initials: body.dataset.initials || "KH",
    project: body.dataset.project || "All projects",
    crumbs: body.dataset.crumbs,
    inbox: body.dataset.inbox ?? "2",
    unread: body.dataset.unread !== "0",
  };

  const app = document.createElement("div");
  app.className = "app" + (body.dataset.collapsed ? " is-collapsed" : "");
  app.innerHTML = sidebar(opts) + `<div class="main">${topbar(opts)}<div class="mobile-bar">${brand()}<strong>SourceRipple</strong><span class="spacer"></span><span class="icon-hit" aria-label="Search"><i data-lucide="search"></i></span><span class="icon-hit" aria-label="Open menu"><i data-lucide="menu"></i></span></div></div>`;
  app.querySelector(".main").appendChild(page);
  body.prepend(app);
}

function tickRing(el) {
  const [cx, cy, r, count, major] = el.dataset.ticks.split(" ").map(Number);
  let d = "";

  for (let i = 0; i < count; i++) {
    const a = (i / count) * Math.PI * 2;
    const len = i % major === 0 ? 12 : 5;
    const x1 = cx + Math.cos(a) * r;
    const y1 = cy + Math.sin(a) * r;
    const x2 = cx + Math.cos(a) * (r + len);
    const y2 = cy + Math.sin(a) * (r + len);
    d += `M${x1.toFixed(1)} ${y1.toFixed(1)}L${x2.toFixed(1)} ${y2.toFixed(1)}`;
  }

  el.setAttribute("d", d);
}

function openMenu() {
  if (!new URLSearchParams(location.search).has("menu")) return;
  document.body.classList.add("is-menu-open");

  const toggle = document.querySelector(".m-menu");
  if (toggle) {
    toggle.setAttribute("aria-expanded", "true");
    toggle.setAttribute("aria-label", "Close menu");
    toggle.innerHTML = '<i data-lucide="x"></i>';
  }

  const sidebar = document.querySelector(".sidebar");
  if (sidebar) {
    sidebar.insertAdjacentHTML("afterbegin", '<button class="drawer-close" aria-label="Close menu"><i data-lucide="x"></i></button>');
  }
}

mount();
openMenu();
document.querySelectorAll("[data-ticks]").forEach(tickRing);
document.querySelectorAll("[data-brand]").forEach((el) => (el.innerHTML = brand()));
if (window.lucide) window.lucide.createIcons();
