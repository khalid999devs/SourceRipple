import { useQueries } from '@tanstack/react-query';
import { CircleDot, CirclePlus, Keyboard } from 'lucide-react';
import { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router';

import { DataState } from '@/components/shared/data/DataState';
import { RelativeTime } from '@/components/shared/data/RelativeTime';
import { StatusBadge } from '@/components/shared/data/StatusBadge';
import { Button } from '@/components/ui/form/button';
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogHeader,
  DialogTitle,
  DialogTrigger,
} from '@/components/ui/overlay/dialog';
import { useMe } from '@/features/auth/api';
import { useProjectScope } from '@/features/projects/useProjectScope';
import { hasRole } from '@/lib/roles';
import { cn } from '@/lib/utils';
import { type InboxFilters, usePreferencesStore } from '@/stores/preferences-store';

import { type Impact, isOpenImpact, projectImpacts } from '../api';
import { ImpactReviewSheet } from '../components/ImpactReviewSheet';

const statuses = ['NEW', 'INVESTIGATING', 'RESOLVED', 'DISMISSED'];
const confidences = ['MATCHED', 'UNCERTAIN'];
const dates = ['7', '30', '90'];
const filterParams: Record<keyof InboxFilters, string> = {
  projectId: 'project',
  status: 'status',
  confidence: 'confidence',
  sourceId: 'source',
  date: 'date',
};

export function ImpactInboxPage() {
  const { projects } = useProjectScope();
  const { data: me } = useMe();
  const [params, setParams] = useSearchParams();
  const savedFilters = usePreferencesStore((state) => state.inboxFilters);
  const saveFilters = usePreferencesStore((state) => state.setInboxFilters);
  const [limit, setLimit] = useState(30);
  const [loadedOn] = useState(Date.now);
  const availableProjects = projects.data?.filter((project) => project.id) ?? [];
  const changeId = params.get('change');
  const scopedFilters = {
    status: statuses.find((value) => value === params.get(filterParams.status)),
    confidence: confidences.find((value) => value === params.get(filterParams.confidence)),
    sourceId: params.get(filterParams.sourceId) ?? undefined,
    date: dates.find((value) => value === params.get(filterParams.date)),
  };
  const filters = changeId ? scopedFilters : savedFilters;
  const requestedProject =
    params.get(filterParams.projectId) ?? (changeId ? undefined : savedFilters.projectId);
  const projectId = availableProjects.find((project) => project.id === requestedProject)?.id ?? '';
  const results = useQueries({
    queries: availableProjects.map((project) => projectImpacts(project.id ?? '')),
  });
  const all = results
    .flatMap((result) => result.data ?? [])
    .sort((a, b) => (Date.parse(b.createdAt ?? '') || 0) - (Date.parse(a.createdAt ?? '') || 0));
  const currentProject = all.filter(
    (item) =>
      (!projectId || item.projectId === projectId) && (!changeId || item.changeId === changeId),
  );
  const open = currentProject.filter(isOpenImpact);
  const sources = new Map(
    currentProject.flatMap((item) =>
      item.sourceId ? [[item.sourceId, item.canonicalUrl ?? item.sourceId] as const] : [],
    ),
  );
  const sourceId = filters.sourceId && sources.has(filters.sourceId) ? filters.sourceId : '';
  const cutoff = filters.date ? loadedOn - Number(filters.date) * 86_400_000 : 0;
  const filtered = currentProject.filter(
    (item) =>
      (!filters.status || item.reviewStatus === filters.status) &&
      (!filters.confidence || item.confidence === filters.confidence) &&
      (!sourceId || item.sourceId === sourceId) &&
      (!filters.date || Date.parse(item.createdAt ?? '') >= cutoff),
  );
  const selected = params.get('selected');
  const selectedIndex = filtered.findIndex((item) => item.impactId === selected);
  const canReview = hasRole(me?.roles, 'REVIEWER') || hasRole(me?.roles, 'MAINTAINER');
  const pending = projects.isLoading || results.some((query) => query.isLoading);
  const errors = results.filter((query) => query.isError);

  function select(id?: string) {
    setParams(
      (before) => {
        const next = new URLSearchParams(before);
        if (id) next.set('selected', id);
        else next.delete('selected');
        return next;
      },
      { replace: Boolean(selected && id) },
    );
  }

  function filter(key: keyof InboxFilters, value: string) {
    setLimit(30);
    if (!changeId) {
      saveFilters({
        ...savedFilters,
        [key]: value || undefined,
        ...(key === 'projectId' ? { sourceId: undefined } : {}),
      });
    }
    if (changeId || key === 'projectId') {
      setParams(
        (before) => {
          const next = new URLSearchParams(before);
          const param = filterParams[key];
          if (value) next.set(param, value);
          else next.delete(param);
          if (key === 'projectId') next.delete(filterParams.sourceId);
          return next;
        },
        { replace: true },
      );
    }
  }

  function clearFilters() {
    if (!changeId) saveFilters({});
    setLimit(30);
    setParams(
      (before) => {
        const next = new URLSearchParams(before);
        for (const param of Object.values(filterParams)) next.delete(param);
        return next;
      },
      { replace: true },
    );
  }

  const previous = selectedIndex > 0 ? filtered[selectedIndex - 1]?.impactId : undefined;
  const next = selectedIndex >= 0 ? filtered[selectedIndex + 1]?.impactId : undefined;

  return (
    <section
      className={cn(
        'mx-auto w-full max-w-[1440px] space-y-4 px-4 py-5 lg:px-8 lg:py-6',
        selected && 'xl:pr-[632px]',
      )}
    >
      <header className="space-y-1">
        <h1 className="text-[22px] font-semibold">Impact Inbox</h1>
        {!pending && !errors.length && !projects.isError && (
          <p className="text-sm text-muted-foreground">
            {open.length} open · {open.filter((item) => item.reviewStatus === 'NEW').length} new
          </p>
        )}
      </header>
      <section
        className="-mx-4 flex [scrollbar-width:none] gap-2 overflow-x-auto px-4 py-1 sm:mx-0 sm:flex-wrap sm:px-0"
        aria-label="Filters"
      >
        <Filter
          name="Project"
          value={projectId}
          onChange={(value) => filter('projectId', value)}
          options={availableProjects.flatMap((item) =>
            item.id ? [[item.id, item.name ?? item.id]] : [],
          )}
        />
        <Filter
          name="Status"
          value={filters.status ?? ''}
          onChange={(value) => filter('status', value)}
          options={statuses.map((item) => [item, item])}
        />
        <Filter
          name="Confidence"
          value={filters.confidence ?? ''}
          onChange={(value) => filter('confidence', value)}
          options={confidences.map((item) => [item, item])}
        />
        <Filter
          name="Source"
          value={sourceId}
          onChange={(value) => filter('sourceId', value)}
          options={[...sources]}
        />
        <Filter
          name="Date"
          value={filters.date ?? ''}
          onChange={(value) => filter('date', value)}
          options={[
            ['7', 'Last 7 days'],
            ['30', 'Last 30 days'],
            ['90', 'Last 90 days'],
          ]}
        />
      </section>
      {errors.length > 0 && (
        <DataState
          kind="error"
          title="Could not load every project’s impacts"
          detail="Some impacts may be missing from the inbox."
          onRetry={() => errors.forEach((query) => void query.refetch())}
        />
      )}
      {pending ? (
        <DataState kind="loading" />
      ) : projects.isError ? (
        <DataState
          kind="error"
          title="Could not load projects"
          detail={projects.error.message}
          onRetry={() => void projects.refetch()}
        />
      ) : !filtered.length ? (
        <DataState
          kind="empty"
          title={currentProject.length ? 'No matching impacts' : 'No impacts yet'}
          detail={
            currentProject.length
              ? 'Try clearing the filters.'
              : 'Impacts appear when a change affects a mapped dependency.'
          }
        />
      ) : (
        <ul aria-label="Impacts" className="divide-y overflow-hidden rounded-xl border bg-card">
          {filtered
            .slice(0, limit)
            .map(
              (impact) =>
                impact.impactId && (
                  <ImpactRow
                    key={impact.impactId}
                    impact={impact}
                    selected={impact.impactId === selected}
                    onSelect={() => select(impact.impactId)}
                  />
                ),
            )}
        </ul>
      )}
      {!pending && !projects.isError && (
        <footer className="flex flex-wrap items-center gap-3 text-xs text-muted-foreground">
          <span className="hidden sm:inline">
            {Math.min(limit, filtered.length)} of {currentProject.length} impacts
          </span>
          {filtered.length !== currentProject.length && (
            <span className="hidden sm:inline">
              · {currentProject.length - filtered.length} hidden by filters
            </span>
          )}
          <Button variant="link" size="sm" onClick={clearFilters}>
            Clear filters
          </Button>
          {filtered.length > limit && (
            <Button size="sm" variant="secondary" onClick={() => setLimit(limit + 30)}>
              Show more
            </Button>
          )}
          <Shortcuts />
        </footer>
      )}
      {selected && (
        <ImpactReviewSheet
          key={selected}
          id={selected}
          canReview={canReview}
          close={() => select()}
          previous={previous ? () => select(previous) : undefined}
          next={next ? () => select(next) : undefined}
        />
      )}
    </section>
  );
}

function Filter({
  name,
  value,
  options,
  onChange,
}: {
  name: string;
  value: string;
  options: [string, string][];
  onChange: (value: string) => void;
}) {
  const selected = options.find(([id]) => id === value)?.[1];

  return (
    <label
      className={cn(
        'relative inline-flex h-9 max-w-52 shrink-0 items-center rounded-full border px-3 pl-8 text-xs text-muted-foreground focus-within:ring-2 focus-within:ring-ring sm:h-8',
        selected ? 'border-solid bg-card' : 'border-dashed bg-transparent',
      )}
    >
      <span aria-hidden className="truncate">
        {selected ? name + ': ' + selected : name}
      </span>
      <select
        aria-label={name}
        value={value}
        onChange={(event) => onChange(event.target.value)}
        className="absolute inset-0 size-full cursor-pointer opacity-0"
      >
        <option value="">{name}</option>
        {options.map(([id, label]) => (
          <option key={id} value={id}>
            {name}: {label}
          </option>
        ))}
      </select>
      {selected ? (
        <CircleDot
          className="pointer-events-none absolute left-3 size-3.5 text-amber"
          aria-hidden
        />
      ) : (
        <CirclePlus
          className="pointer-events-none absolute left-3 size-3.5 text-muted-foreground"
          aria-hidden
        />
      )}
    </label>
  );
}

function ImpactRow({
  impact,
  selected,
  onSelect,
}: {
  impact: Impact;
  selected: boolean;
  onSelect: () => void;
}) {
  const {
    reviewStatus,
    confidence,
    projectName,
    displayName,
    externalId,
    canonicalUrl,
    sectionKey,
    evidence,
  } = impact;

  return (
    <li>
      <button
        type="button"
        aria-haspopup="dialog"
        aria-current={selected ? 'true' : undefined}
        onClick={onSelect}
        className="block w-full space-y-1 px-4 py-3.5 text-left hover:bg-surface-2 sm:border-l-2 sm:border-transparent sm:aria-current:border-primary sm:aria-current:bg-surface-2"
      >
        <span className="mb-2 flex flex-wrap items-center gap-2">
          {reviewStatus && <StatusBadge status={reviewStatus} />}
          {confidence && <StatusBadge status={confidence} />}
          <span className="ml-auto text-xs">
            <RelativeTime at={impact.createdAt} />
          </span>
        </span>
        <span className="block text-sm font-medium break-all">
          {projectName ?? 'Impact'}{' '}
          <span className="font-mono text-xs text-muted-foreground">
            · {displayName ?? externalId ?? 'Dependency'}
          </span>
        </span>
        <span className="block text-xs break-all text-muted-foreground">
          {canonicalUrl ?? 'Source'} ›{' '}
          <span className="font-mono">{sectionKey ?? evidence?.key ?? 'Whole page'}</span>
        </span>
        {(evidence?.oldText || evidence?.newText) && (
          <span className="block truncate font-mono text-xs leading-relaxed text-muted-foreground">
            {evidence.oldText && <del className="text-rose no-underline">{evidence.oldText}</del>}
            {evidence.oldText && evidence.newText && ' → '}
            {evidence.newText && (
              <ins className="text-emerald no-underline">{evidence.newText}</ins>
            )}
          </span>
        )}
      </button>
    </li>
  );
}

function Shortcuts() {
  const [open, setOpen] = useState(false);
  useEffect(() => {
    function show(event: KeyboardEvent) {
      if (event.key !== '?' || event.altKey || event.ctrlKey || event.metaKey) return;
      if (
        event.target instanceof HTMLElement &&
        event.target.closest('input,textarea,select,[contenteditable],[role="dialog"]')
      )
        return;
      event.preventDefault();
      setOpen(true);
    }
    window.addEventListener('keydown', show);
    return () => window.removeEventListener('keydown', show);
  }, []);

  return (
    <Dialog open={open} onOpenChange={setOpen}>
      <DialogTrigger asChild>
        <Button variant="ghost" size="sm" className="ml-auto hidden sm:inline-flex">
          <Keyboard />
          Keyboard shortcuts <kbd className="rounded border px-1 font-mono">?</kbd>
        </Button>
      </DialogTrigger>
      <DialogContent>
        <DialogHeader>
          <DialogTitle>Keyboard shortcuts</DialogTitle>
          <DialogDescription>Navigate the Impact Inbox with your keyboard.</DialogDescription>
        </DialogHeader>
        <dl className="grid grid-cols-[auto_1fr] gap-2 text-sm">
          <dt>
            <kbd>Tab</kbd>
          </dt>
          <dd>Move between controls</dd>
          <dt>
            <kbd>Enter</kbd>
          </dt>
          <dd>Open the focused impact</dd>
          <dt>
            <kbd>Esc</kbd>
          </dt>
          <dd>Close the detail panel</dd>
          <dt>
            <kbd>?</kbd>
          </dt>
          <dd>Show keyboard shortcuts</dd>
        </dl>
      </DialogContent>
    </Dialog>
  );
}
