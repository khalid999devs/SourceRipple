import {
  Bell,
  Blocks,
  Eye,
  FileDiff,
  Folder,
  Globe,
  Inbox,
  LayoutGrid,
  Webhook,
  Workflow,
  type LucideIcon,
} from 'lucide-react';

import { features } from '@/app/features';

type Tone = 'new' | 'investigating' | 'resolved';

const NAV: [string, LucideIcon, string?][] = [
  ['Overview', LayoutGrid],
  ['Inbox', Inbox, '2'],
  ...(features.inAppNotifications ? [['Notifications', Bell] as [string, LucideIcon]] : []),
];

const WORKSPACE: [string, LucideIcon][] = [
  ['Projects', Folder],
  ['Sources', Globe],
  ['Changes', FileDiff],
  ['Dependencies', Workflow],
  ['Integrations', Blocks],
];

const PROJECTS = [
  ['E-commerce', 'var(--primary)', '2'],
  ['Fitness', 'var(--emerald)', ''],
  ['Mobile Checkout', 'var(--orange)', ''],
] as const;

const IMPACTS: [string, string, string, string, Tone][] = [
  ['payment-service', 'IMP-41', 'payments/parameters changed on pay.vendor.dev', '2m', 'new'],
  ['checkout-module', 'IMP-40', 'payments/parameters changed on pay.vendor.dev', '2m', 'new'],
  [
    'nutrition-sync',
    'IMP-37',
    'nutrition/limits changed on api.foodfacts.dev',
    '3d',
    'investigating',
  ],
  ['api-throttle', 'IMP-33', 'rate-limits changed on status.vendor.dev', '5d', 'resolved'],
];

export function Ring({ tone }: { tone: Tone }) {
  return (
    <svg viewBox="0 0 14 14" className={`st-ring is-${tone}`} aria-hidden="true">
      <circle cx="7" cy="7" r="6" fill="none" stroke="currentColor" strokeWidth="1.5" />
      {tone === 'investigating' && <path d="M7 3a4 4 0 0 1 0 8z" fill="currentColor" />}
      {tone === 'resolved' && <circle cx="7" cy="7" r="4" fill="currentColor" />}
    </svg>
  );
}

function Tile({ name, colour }: { name: string; colour: string }) {
  return (
    <span className="tile" style={{ background: colour }}>
      {name.charAt(0)}
    </span>
  );
}

/** A drawn copy of the Impact Inbox, so the hero stays sharp and light at any width. */
export function InboxWindow() {
  return (
    <div
      className="win"
      role="img"
      aria-label="The SourceRipple Inbox: two new impacts on payments/parameters, with the diff from customer_id to customer_reference"
    >
      <div className="win-side" aria-hidden="true">
        <div className="win-item is-org">
          <Tile name="Northwind" colour="var(--primary)" />
          Northwind
        </div>
        {NAV.map(([label, Icon, count]) => (
          <div key={label} className={`win-item ${label === 'Inbox' ? 'is-on' : ''}`}>
            <Icon className="lucide" />
            {label}
            {count && <span className="n">{count}</span>}
          </div>
        ))}
        <p className="win-group">Workspace</p>
        {WORKSPACE.map(([label, Icon]) => (
          <div key={label} className="win-item">
            <Icon className="lucide" />
            {label}
          </div>
        ))}
        <p className="win-group">Projects</p>
        {PROJECTS.map(([name, colour, count]) => (
          <div key={name} className="win-item">
            <Tile name={name} colour={colour} />
            {name}
            {count && <span className="n">{count}</span>}
          </div>
        ))}
      </div>

      <div className="win-main" aria-hidden="true">
        <div className="win-list">
          <div className="win-head">
            <b>Inbox</b>
            <span className="subtle">4</span>
            <span className="chip">New · Investigating</span>
          </div>
          {IMPACTS.map(([name, id, line, when, tone], index) => (
            <div key={id} className={`win-row ${index === 0 ? 'is-on' : ''}`}>
              <Ring tone={tone} />
              <div className="body">
                <div className="top">
                  <b>{name}</b>
                  <span className="mono subtle">{id}</span>
                  <span className="when">{when}</span>
                </div>
                <p>{line}</p>
              </div>
            </div>
          ))}
        </div>

        <div className="win-detail">
          <h3>payments/parameters changed</h3>
          <p className="muted">
            One section of pay.vendor.dev/docs/payments changed. payment-service depends on it.
          </p>
          <div className="win-diff">
            <div className="h">payments/parameters · v11 → v12</div>
            <div className="l ctx"> amount · integer · required</div>
            <div className="l del">- customer_id · string · required</div>
            <div className="l add">+ customer_reference · string · required</div>
            <div className="l ctx"> currency · string · required</div>
          </div>
          <h4>Activity</h4>
          <div className="ev">
            <span className="av">
              <Eye className="lucide" />
            </span>
            <b>Monitor</b> checked pay.vendor.dev · 200 · 142 ms · 2m ago
          </div>
          <div className="ev">
            <span className="av">
              <Webhook className="lucide" />
            </span>
            <b>Webhook</b> sent impact.detected · 200 · 2m ago
          </div>
          <div className="note">
            <div className="ev">
              <span className="av">KR</span>
              <b>Kayes</b> · just now
            </div>
            <p>Renaming the field in the payment client now. Checkout reads it too.</p>
          </div>
        </div>

        <div className="win-props">
          <p className="t">Properties</p>
          <div className="p">
            <Ring tone="new" />
            New
          </div>
          <div className="p">
            <Workflow className="lucide" />
            Matched section
          </div>
          <div className="p">
            <Tile name="E-commerce" colour="var(--primary)" />
            E-commerce
          </div>
          <div className="p">
            <Eye className="lucide" />
            Every 6 hours
          </div>
          <p className="t">Dependents</p>
          <div className="pills">
            <span className="chip">
              <i />
              payment-service
            </span>
            <span className="chip">
              <i />
              checkout-module
            </span>
          </div>
        </div>
      </div>
    </div>
  );
}
