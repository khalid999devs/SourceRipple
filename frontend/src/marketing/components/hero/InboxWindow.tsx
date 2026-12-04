import {
  ArrowUpRight,
  Bell,
  ChevronDown,
  ChevronsUpDown,
  ChevronUp,
  CirclePlus,
  FolderKanban,
  PanelLeft,
  Plus,
  X,
} from 'lucide-react';

import { features } from '@/app/features';
import { NAV_GROUPS } from '@/components/layout/sidebar/nav-items';
import { StatusBadge } from '@/components/shared/data/StatusBadge';
import { buttonVariants } from '@/components/ui/form/button-variants';
import { cn } from '@/lib/utils';

interface DrawnImpact {
  status: 'NEW' | 'INVESTIGATING' | 'RESOLVED';
  project: string;
  dependency: string;
  source: string;
  section: string;
  before: string;
  after: string;
  when: string;
}

// The impact shown open in the review panel.
const OPEN_IMPACT: DrawnImpact = {
  status: 'NEW',
  project: 'E-commerce',
  dependency: 'payment-service',
  source: 'pay.vendor.dev/docs/payments',
  section: 'payments/parameters',
  before: 'customer_id',
  after: 'customer_reference',
  when: '2m ago',
};

const IMPACTS: DrawnImpact[] = [
  OPEN_IMPACT,
  {
    status: 'NEW',
    project: 'Mobile Checkout',
    dependency: 'checkout-module',
    source: 'pay.vendor.dev/docs/payments',
    section: 'payments/parameters',
    before: 'customer_id',
    after: 'customer_reference',
    when: '2m ago',
  },
  {
    status: 'INVESTIGATING',
    project: 'Fitness App',
    dependency: 'nutrition-sync',
    source: 'api.foodfacts.dev/docs',
    section: 'nutrition/limits',
    before: '100 requests per minute',
    after: '60 requests per minute',
    when: '3d ago',
  },
  {
    status: 'RESOLVED',
    project: 'E-commerce',
    dependency: 'api-throttle',
    source: 'status.vendor.dev',
    section: 'rate-limits',
    before: 'burst 50',
    after: 'burst 20',
    when: '5d ago',
  },
];

const FILTERS = ['Project', 'Status', 'Confidence', 'Source', 'Date'];

// The sidebar a maintainer sees, taken from the app's own list so the two never drift apart.
const SIDEBAR = NAV_GROUPS.map((group) => ({
  ...group,
  items: group.items.filter((item) => !item.role),
}));

const ITEM = 'flex h-[30px] items-center gap-2.5 rounded-md px-2 text-[13px] text-foreground/80';

function Sidebar() {
  return (
    <div className="flex w-[244px] shrink-0 flex-col max-[900px]:hidden">
      <div className="flex h-[calc(3.5rem+1px)] shrink-0 items-center px-3 pt-2">
        <div className="flex h-8 w-full items-center gap-2 px-2 text-[13px]">
          <span className="grid size-5 shrink-0 place-items-center rounded-[5px] bg-primary-solid text-[11px] font-semibold text-primary-foreground">
            N
          </span>
          <span className="font-medium">Northwind</span>
        </div>
      </div>

      <div className="flex flex-1 flex-col px-3 pt-6 pb-3">
        {SIDEBAR.map((group, index) => (
          <div key={group.label ?? index} className="flex flex-col gap-px">
            {group.label && <p className="px-2 pt-4 pb-1 text-xs text-subtle">{group.label}</p>}
            {group.items.map(({ label, icon: Icon }) => (
              <span
                key={label}
                className={cn(ITEM, label === 'Inbox' && 'bg-surface-3 text-foreground')}
              >
                <Icon
                  strokeWidth={1.75}
                  className={cn(
                    'size-4 shrink-0',
                    label === 'Inbox' ? 'text-foreground' : 'text-muted-foreground',
                  )}
                />
                {label}
              </span>
            ))}
            {index === 0 && features.inAppNotifications && (
              <span className={ITEM}>
                <Bell strokeWidth={1.75} className="size-4 shrink-0 text-muted-foreground" />
                Notifications
              </span>
            )}
          </div>
        ))}
      </div>

      <div className="px-3 pb-3">
        <div className="flex h-10 items-center gap-2 px-2 text-[13px]">
          <span className="grid size-6 shrink-0 place-items-center rounded-full bg-surface-3 text-[10px] font-medium">
            AM
          </span>
          <span className="flex min-w-0 flex-1 flex-col leading-tight">
            <span className="truncate font-medium">Alex Morgan</span>
            <span className="truncate text-xs text-muted-foreground">Maintainer</span>
          </span>
          <ChevronsUpDown className="size-4 shrink-0 text-muted-foreground" />
        </div>
      </div>
    </div>
  );
}

function TopBar() {
  return (
    <div className="flex h-12 shrink-0 items-center justify-between gap-3 border-b px-5">
      <div className="flex items-center gap-1">
        <span className="-ml-1.5 grid size-7 place-items-center rounded-md text-muted-foreground">
          <PanelLeft className="size-4" />
        </span>
        <span
          className={cn(
            buttonVariants({ variant: 'outline', size: 'sm' }),
            'text-muted-foreground max-[720px]:hidden',
          )}
        >
          <FolderKanban />
          All projects
          <ChevronsUpDown />
        </span>
      </div>
      <span className={buttonVariants({ size: 'md' })}>
        <Plus />
        New watch
      </span>
    </div>
  );
}

function ImpactRow({ impact, selected }: { impact: DrawnImpact; selected: boolean }) {
  return (
    <li>
      <div
        className={cn(
          'space-y-1 border-l-2 border-transparent px-4 py-3.5',
          selected && 'border-primary bg-surface-2',
        )}
      >
        <span className="mb-2 flex items-center gap-2">
          <StatusBadge status={impact.status} />
          <span className="ml-auto font-mono text-xs text-muted-foreground">{impact.when}</span>
        </span>
        <span className="block text-sm font-medium">
          {impact.project}{' '}
          <span className="font-mono text-xs text-muted-foreground">· {impact.dependency}</span>
        </span>
        <span className="block truncate text-xs text-muted-foreground">
          {impact.source} › <span className="font-mono">{impact.section}</span>
        </span>
        <span className="block truncate font-mono text-xs leading-relaxed text-muted-foreground">
          <del className="text-rose no-underline">{impact.before}</del>
          {' → '}
          <ins className="text-emerald no-underline">{impact.after}</ins>
        </span>
      </div>
    </li>
  );
}

function Inbox() {
  const open = IMPACTS.filter((impact) => impact.status !== 'RESOLVED');
  const fresh = open.filter((impact) => impact.status === 'NEW');

  return (
    <div className="min-w-0 flex-1 space-y-4 px-8 py-6 max-[720px]:px-4 max-[720px]:py-5">
      <div className="space-y-1">
        <p className="text-[22px] font-semibold">Impact Inbox</p>
        <p className="text-sm text-muted-foreground">
          {open.length} open · {fresh.length} new
        </p>
      </div>

      <div className="flex gap-2 overflow-hidden py-1">
        {FILTERS.map((name) => (
          <span
            key={name}
            className="relative inline-flex h-8 shrink-0 items-center rounded-full border border-dashed px-3 pl-8 text-xs text-muted-foreground"
          >
            <CirclePlus className="absolute left-3 size-3.5" />
            {name}
          </span>
        ))}
      </div>

      <ul className="divide-y overflow-hidden rounded-xl border bg-card">
        {IMPACTS.map((impact) => (
          <ImpactRow key={impact.dependency} impact={impact} selected={impact === OPEN_IMPACT} />
        ))}
      </ul>

      <p className="flex items-center gap-3 text-xs text-muted-foreground">
        {IMPACTS.length} of {IMPACTS.length} impacts
        <span className="text-primary">Clear filters</span>
      </p>
    </div>
  );
}

function ReviewPanel() {
  const impact = OPEN_IMPACT;

  return (
    <div className="relative flex w-[500px] shrink-0 flex-col border-l bg-surface-1 max-[1180px]:hidden">
      <X className="absolute top-4 right-4 size-4 text-muted-foreground" />

      <div className="flex flex-col gap-1.5 border-b px-5 py-[18px] pr-12">
        <div className="flex items-center gap-2">
          <StatusBadge status={impact.status} />
          <span className="font-semibold tracking-tight">
            {impact.project}
            <span className="ml-1 font-mono text-sm text-muted-foreground">
              · {impact.dependency}
            </span>
          </span>
          <span className="ml-auto flex text-muted-foreground">
            <span className="grid size-9 place-items-center opacity-50">
              <ChevronUp className="size-4" />
            </span>
            <span className="grid size-9 place-items-center">
              <ChevronDown className="size-4" />
            </span>
          </span>
        </div>
        <p className="text-sm text-muted-foreground">
          {impact.source} › <span className="font-mono">{impact.section}</span> · detected{' '}
          <span className="font-mono">{impact.when}</span>
        </p>
      </div>

      <div className="min-h-0 flex-1 space-y-5 overflow-hidden p-5">
        <div className="space-y-2">
          <p className="text-sm font-semibold">Why flagged</p>
          <p className="rounded-md border bg-card p-3 font-mono text-xs">
            {impact.dependency} → {impact.section} → change 12
          </p>
          <p className="text-sm text-muted-foreground">
            The section this dependency is pinned to changed.
          </p>
        </div>

        <div className="space-y-2">
          <div className="flex items-center justify-between gap-2">
            <p className="text-sm font-semibold">Evidence</p>
            <span className={buttonVariants({ variant: 'ghost', size: 'sm' })}>
              Open change <ArrowUpRight />
            </span>
          </div>
          <div className="overflow-hidden rounded-md border bg-card font-mono text-xs">
            <p className="border-b p-2 text-muted-foreground">{impact.section}</p>
            <p className="bg-rose/10 p-2 text-rose">
              − <del>{impact.before}</del>
            </p>
            <p className="bg-emerald/10 p-2 text-emerald">+ {impact.after}</p>
          </div>
        </div>

        <div className="space-y-2 text-sm font-medium">
          <p>Note</p>
          <p className="h-[74px] rounded-md border border-input bg-card p-2 font-normal text-muted-foreground">
            Add context for your team
          </p>
          <p className="text-xs font-normal text-muted-foreground">Required to dismiss.</p>
        </div>
      </div>

      <div className="flex items-center gap-2 border-t p-4">
        <span className={buttonVariants({ variant: 'ghost' })}>Dismiss</span>
        <span className={cn(buttonVariants({ variant: 'secondary' }), 'ml-auto')}>Investigate</span>
        <span className={buttonVariants()}>Resolve</span>
      </div>
    </div>
  );
}

/** A drawn copy of the app's Impact Inbox. It uses the app's own styles, so it follows the theme. */
export function InboxWindow() {
  return (
    <div
      className="win"
      role="img"
      aria-label="The SourceRipple Impact Inbox. A new impact on payments/parameters is open, showing customer_id renamed to customer_reference."
    >
      <div data-surface="workspace" className="flex size-full" aria-hidden="true">
        <Sidebar />
        <div className="flex min-w-0 flex-1 flex-col py-2 pr-2 max-[900px]:pl-2">
          <div className="flex min-h-0 flex-1 flex-col overflow-hidden rounded-xl border bg-surface-1">
            <TopBar />
            <div className="flex min-h-0 flex-1">
              <Inbox />
              <ReviewPanel />
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
