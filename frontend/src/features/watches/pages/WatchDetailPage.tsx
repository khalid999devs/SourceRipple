import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { ChevronLeft, ChevronRight, Clock, RefreshCw } from 'lucide-react';
import { useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router';

import { CopyButton } from '@/components/shared/data/CopyButton';
import { DataState } from '@/components/shared/data/DataState';
import { RelativeTime } from '@/components/shared/data/RelativeTime';
import { StatusBadge } from '@/components/shared/data/StatusBadge';
import { Badge } from '@/components/ui/display/badge';
import { Button } from '@/components/ui/form/button';
import { Input } from '@/components/ui/form/input';
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/overlay/dialog';
import { useMe } from '@/features/auth/api';
import { changesKeys } from '@/features/changes/api';
import { dependenciesKeys, projectDependencies } from '@/features/dependencies/api';
import { impactsKeys } from '@/features/impacts/api';
import { projectsKeys } from '@/features/projects/api';
import { ApiError } from '@/lib/api/api-error';
import { api } from '@/lib/api/client';
import type { components } from '@/lib/api/schema';
import { hasRole } from '@/lib/roles';

import { watchVersions } from '../api';

const runPageSize = 7;

export function WatchDetailPage() {
  const { watchId = '' } = useParams();
  const { data: me } = useMe();
  const client = useQueryClient();
  const navigate = useNavigate();
  const [dialog, setDialog] = useState<'edit' | 'delete'>();
  const [runsPage, setRunsPage] = useState(0);
  const path = { watchId };
  const key = ['watch', watchId] as const;
  const watch = useQuery({
    queryKey: key,
    queryFn: async () =>
      (await api.GET('/api/v1/watches/{watchId}', { params: { path } })).data ?? null,
  });
  const runs = useQuery({
    queryKey: [...key, 'runs', runsPage],
    queryFn: async () =>
      (
        await api.GET('/api/v1/watches/{watchId}/runs', {
          params: { path, query: { page: runsPage, size: runPageSize } },
        })
      ).data ?? null,
  });
  const versions = useQuery(watchVersions(watchId));
  const sections = useQuery({
    queryKey: [...key, 'sections'],
    queryFn: async () =>
      (await api.GET('/api/v1/watches/{watchId}/sections', { params: { path } })).data ?? [],
  });
  const projectId = watch.data?.projectId ?? '';
  const dependencies = useQuery({
    ...projectDependencies(projectId),
    enabled: Boolean(projectId) && dialog === 'delete',
  });
  const dependencyCount = dependencies.data?.filter((item) => item.watchId === watchId).length;
  const invalidate = () =>
    Promise.all([
      client.invalidateQueries({ queryKey: key }),
      client.invalidateQueries({ queryKey: projectsKeys.all }),
    ]);
  const check = useMutation({
    mutationFn: async () =>
      (await api.POST('/api/v1/watches/{watchId}/check', { params: { path } })).data ?? null,
    meta: { errorShownInline: true },
    onSuccess: async () => {
      await Promise.all([
        invalidate(),
        client.invalidateQueries({ queryKey: changesKeys.all }),
        client.invalidateQueries({ queryKey: impactsKeys.all }),
      ]);
    },
  });
  const update = useMutation({
    mutationFn: (body: components['schemas']['UpdateWatchRequest']) =>
      api.PATCH('/api/v1/watches/{watchId}', { params: { path }, body }),
    onSuccess: async () => {
      setDialog(undefined);
      await invalidate();
    },
  });
  const remove = useMutation({
    mutationFn: () => api.DELETE('/api/v1/watches/{watchId}', { params: { path } }),
    onSuccess: async () => {
      await Promise.all([
        client.invalidateQueries({ queryKey: projectsKeys.all }),
        client.invalidateQueries({ queryKey: dependenciesKeys.project(projectId) }),
        client.invalidateQueries({ queryKey: impactsKeys.project(projectId) }),
      ]);
      await navigate(
        watch.data?.projectId ? `/app/projects/${watch.data.projectId}` : '/app/watches',
        { replace: true },
      );
    },
  });
  if (watch.isPending) return <DataState kind="loading" />;
  if (watch.isError)
    return (
      <DataState
        kind="error"
        title="Couldn't load watch"
        detail={watch.error.message}
        onRetry={() => void watch.refetch()}
      />
    );
  if (!watch.data)
    return (
      <DataState kind="empty" title="Watch unavailable" detail="Open another watch from Sources." />
    );
  const item = watch.data;
  const canEdit = hasRole(me?.roles, 'MAINTAINER');

  return (
    <div className="mx-auto w-full max-w-[1440px] space-y-6 px-4 py-5 lg:px-8 lg:py-6">
      <header className="flex flex-wrap items-end justify-between gap-3">
        <div className="min-w-0">
          <div className="flex flex-wrap items-center gap-2">
            <h1 className="text-[22px] font-semibold break-all">
              {item.name ?? versions.data?.[0]?.title ?? item.canonicalUrl}
            </h1>
            {item.status && <StatusBadge status={item.status} />}
          </div>
          <div className="mt-1 flex flex-wrap items-center gap-2 font-mono text-xs text-muted-foreground">
            <span className="truncate">{item.canonicalUrl}</span>
            {item.canonicalUrl && <CopyButton value={item.canonicalUrl} label="Copy source URL" />}
            {item.kind && <Badge variant="tag">{item.kind}</Badge>}
            {!!item.intervalHours && (
              <span className="inline-flex items-center gap-1 text-muted-foreground">
                <Clock className="size-3" aria-hidden /> every {item.intervalHours}h
                {item.nextCheckAt && (
                  <>
                    {' '}
                    · next check <RelativeTime at={item.nextCheckAt} />
                  </>
                )}
              </span>
            )}
          </div>
        </div>
        {canEdit && (
          <div className="flex flex-wrap gap-2">
            <Button variant="secondary" onClick={() => setDialog('edit')}>
              Edit watch
            </Button>
            <Button
              disabled={check.isPending || item.status === 'PAUSED_BY_ADMIN'}
              onClick={() => check.mutate()}
            >
              <RefreshCw aria-hidden className={check.isPending ? 'animate-spin' : ''} />
              {check.isPending ? 'Checking…' : 'Check now'}
            </Button>
          </div>
        )}
      </header>
      {(check.error || check.data?.outcome) && (
        <div
          role="status"
          className="flex flex-wrap items-center gap-2 rounded-lg border bg-card px-4 py-3 text-sm"
        >
          {check.error ? (
            <span className="text-rose">
              {check.error.message}
              {check.error instanceof ApiError &&
                check.error.retryAfterSeconds &&
                ` Try again in ${check.error.retryAfterSeconds}s.`}
            </span>
          ) : (
            <>
              {check.data?.outcome && <StatusBadge status={check.data.outcome} />}
              {check.data?.httpStatus != null && (
                <span className="font-mono text-xs text-muted-foreground">
                  HTTP {check.data.httpStatus}
                </span>
              )}
              {check.data?.changeEventId && (
                <Link
                  className="text-primary"
                  to={`/app/changes/${check.data.changeEventId}?project=${projectId}`}
                >
                  Open change
                </Link>
              )}
            </>
          )}
        </div>
      )}
      <div className="grid gap-4 lg:grid-cols-[minmax(0,1.6fr)_minmax(0,1fr)]">
        <div className="min-w-0 space-y-4">
          <section className="rounded-xl border bg-card">
            <h2 className="border-b px-4 py-3.5 text-sm font-semibold">Run history</h2>
            {runs.isPending ? (
              <DataState kind="loading" />
            ) : runs.isError ? (
              <DataState
                kind="error"
                title="Couldn't load runs"
                detail={runs.error.message}
                onRetry={() => void runs.refetch()}
              />
            ) : runs.data?.items?.length ? (
              <>
                <div className="overflow-x-auto">
                  <table className="w-full min-w-[39rem] text-left text-xs">
                    <thead className="h-9 border-b font-mono text-[11px] text-muted-foreground uppercase">
                      <tr>
                        {['Outcome', 'Trigger', 'HTTP', 'Duration', 'Started', 'Result'].map(
                          (label) => (
                            <th key={label} scope="col" className="px-4 font-normal">
                              {label}
                            </th>
                          ),
                        )}
                      </tr>
                    </thead>
                    <tbody className="divide-y">
                      {runs.data.items.map((run) => (
                        <tr key={run.runId} className="h-12">
                          <td className="px-4 whitespace-nowrap">
                            {run.outcome && <StatusBadge status={run.outcome} />}
                          </td>
                          <td className="px-4 text-muted-foreground capitalize">
                            {run.trigger?.toLowerCase() ?? '—'}
                          </td>
                          <td className="px-4 font-mono text-muted-foreground">
                            {run.httpStatus ?? '—'}
                          </td>
                          <td className="px-4 font-mono whitespace-nowrap text-muted-foreground">
                            {run.durationMs == null
                              ? '—'
                              : run.durationMs.toLocaleString('en-GB') + ' ms'}
                          </td>
                          <td className="px-4 whitespace-nowrap">
                            <RelativeTime at={run.startedAt} />
                          </td>
                          <td className="px-4 text-muted-foreground">
                            {run.errorCode ? (
                              <span className="text-rose">{run.errorCode}</span>
                            ) : run.outcome === 'NOT_MODIFIED' ? (
                              'Not modified'
                            ) : run.outcome === 'UNCHANGED' ? (
                              'Same content hash'
                            ) : (
                              '—'
                            )}
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
                <nav
                  aria-label="Run pages"
                  className="flex items-center justify-end gap-2 border-t px-4 py-2"
                >
                  <span className="font-mono text-xs text-muted-foreground">
                    {runsPage * runPageSize + 1}–{runsPage * runPageSize + runs.data.items.length}{' '}
                    of {runs.data.totalItems ?? runs.data.items.length}
                  </span>
                  <Button
                    size="icon"
                    className="size-8"
                    variant="secondary"
                    aria-label="Previous page"
                    disabled={runsPage === 0}
                    onClick={() => setRunsPage(runsPage - 1)}
                  >
                    <ChevronLeft />
                  </Button>
                  <Button
                    size="icon"
                    className="size-8"
                    variant="secondary"
                    aria-label="Next page"
                    disabled={runsPage + 1 >= Number(runs.data.totalPages)}
                    onClick={() => setRunsPage(runsPage + 1)}
                  >
                    <ChevronRight />
                  </Button>
                </nav>
              </>
            ) : (
              <DataState
                kind="empty"
                title="No runs yet"
                detail="A run will appear here after the first check."
              />
            )}
          </section>
          <section className="rounded-xl border bg-card">
            <h2 className="border-b px-4 py-3.5 text-sm font-semibold">Current sections</h2>
            {sections.isPending ? (
              <DataState kind="loading" />
            ) : sections.isError ? (
              <DataState
                kind="error"
                title="Couldn't load sections"
                detail={sections.error.message}
                onRetry={() => void sections.refetch()}
              />
            ) : sections.data?.length ? (
              <ul className="divide-y">
                {sections.data.map((section) => (
                  <li key={section.key} className="px-4 py-3">
                    <details>
                      <summary className="cursor-pointer text-sm">
                        {section.title || section.key}
                        <span className="ml-2 font-mono text-xs text-muted-foreground">
                          {section.key}
                        </span>
                      </summary>
                      <p className="mt-2 text-sm break-words whitespace-pre-wrap text-muted-foreground">
                        {section.text}
                      </p>
                    </details>
                  </li>
                ))}
              </ul>
            ) : (
              <p className="p-4 text-sm text-muted-foreground">No sections yet.</p>
            )}
          </section>
        </div>
        <div className="flex min-w-0 flex-col gap-4">
          <section className="order-2 rounded-xl border bg-card">
            <h2 className="border-b px-4 py-3.5 text-sm font-semibold">Watch settings</h2>
            <dl className="grid grid-cols-[auto_minmax(0,1fr)] gap-3 p-4 text-sm">
              <dt className="text-muted-foreground">Mode</dt>
              <dd>
                <Badge variant="tag">
                  {item.mode === 'SECTIONS'
                    ? `Sections · ${item.sectionKeys?.length ?? 0}`
                    : 'Whole page'}
                </Badge>
              </dd>
              <dt className="text-muted-foreground">Interval</dt>
              <dd>Every {item.intervalHours ?? '—'} hours</dd>
              <dt className="text-muted-foreground">Next check</dt>
              <dd>
                <RelativeTime at={item.nextCheckAt} />
              </dd>
              <dt className="text-muted-foreground">Notify on change</dt>
              <dd>{item.notifyOnChange ? 'On' : 'Off'}</dd>
            </dl>
            {canEdit && (
              <div className="flex flex-wrap gap-2 border-t p-3">
                {item.status !== 'PAUSED_BY_ADMIN' && (
                  <Button
                    size="sm"
                    variant="secondary"
                    disabled={update.isPending}
                    onClick={() =>
                      update.mutate({ status: item.status === 'ACTIVE' ? 'PAUSED' : 'ACTIVE' })
                    }
                  >
                    {item.status === 'ACTIVE' ? 'Pause' : 'Resume'}
                  </Button>
                )}
                <Button
                  size="sm"
                  variant="ghost"
                  className="text-rose"
                  onClick={() => setDialog('delete')}
                >
                  Delete watch
                </Button>
              </div>
            )}
          </section>
          <section className="order-1 rounded-xl border bg-card">
            <h2 className="border-b px-4 py-3.5 text-sm font-semibold">Versions</h2>
            {versions.isPending ? (
              <DataState kind="loading" />
            ) : versions.isError ? (
              <DataState
                kind="error"
                title="Couldn't load versions"
                detail={versions.error.message}
                onRetry={() => void versions.refetch()}
              />
            ) : versions.data?.length ? (
              <ul className="divide-y">
                {versions.data.map((version) => (
                  <li
                    key={version.versionId}
                    className="flex items-center justify-between gap-2 px-4 py-2 text-sm"
                  >
                    <span className="truncate">{version.title ?? 'Untitled version'}</span>
                    <span className="shrink-0 text-xs">
                      <RelativeTime at={version.fetchedAt} />
                    </span>
                  </li>
                ))}
              </ul>
            ) : (
              <p className="p-4 text-sm text-muted-foreground">No versions yet.</p>
            )}
          </section>
        </div>
      </div>
      {dialog === 'edit' && (
        <WatchEditor
          item={item}
          sections={sections.data ?? []}
          busy={update.isPending}
          error={update.error instanceof Error ? update.error.message : undefined}
          save={(body) => update.mutate(body)}
          close={() => setDialog(undefined)}
        />
      )}
      {dialog === 'delete' && (
        <Dialog
          open
          onOpenChange={(open) => {
            if (!open && !remove.isPending) setDialog(undefined);
          }}
        >
          <DialogContent>
            <DialogHeader>
              <DialogTitle>Delete watch?</DialogTitle>
              <DialogDescription>
                {dependencyCount === undefined
                  ? 'Deleting this watch also deletes its dependencies.'
                  : `Deleting this watch also deletes ${dependencyCount} ${dependencyCount === 1 ? 'dependency' : 'dependencies'}.`}
              </DialogDescription>
            </DialogHeader>
            <DialogFooter>
              <Button
                variant="ghost"
                disabled={remove.isPending}
                onClick={() => setDialog(undefined)}
              >
                Cancel
              </Button>
              <Button
                variant="destructive"
                disabled={remove.isPending}
                onClick={() => remove.mutate()}
              >
                Delete watch
              </Button>
            </DialogFooter>
          </DialogContent>
        </Dialog>
      )}
    </div>
  );
}

function WatchEditor({
  item,
  sections,
  busy,
  error,
  save,
  close,
}: {
  item: components['schemas']['WatchResponse'];
  sections: components['schemas']['Section'][];
  busy: boolean;
  error?: string;
  save: (body: components['schemas']['UpdateWatchRequest']) => void;
  close: () => void;
}) {
  const [name, setName] = useState(item.name ?? '');
  const [interval, setInterval] = useState(item.intervalHours ?? 24);
  const [notify, setNotify] = useState(Boolean(item.notifyOnChange));
  const [mode, setMode] = useState(item.mode ?? 'WHOLE_PAGE');
  const [keys, setKeys] = useState(item.sectionKeys ?? []);
  return (
    <Dialog
      open
      onOpenChange={(open) => {
        if (!open && !busy) close();
      }}
    >
      <DialogContent>
        <form
          className="grid gap-4"
          onSubmit={(event) => {
            event.preventDefault();
            save({
              name: name.trim(),
              intervalHours: interval,
              notifyOnChange: notify,
              mode,
              sectionKeys: mode === 'SECTIONS' ? keys : [],
            });
          }}
        >
          <DialogHeader>
            <DialogTitle>Edit watch</DialogTitle>
            <DialogDescription>{item.canonicalUrl}</DialogDescription>
          </DialogHeader>
          <label className="grid gap-2 text-sm">
            Name
            <Input value={name} maxLength={200} onChange={(event) => setName(event.target.value)} />
          </label>
          <label className="grid gap-2 text-sm">
            Check interval (hours)
            <Input
              type="number"
              min={1}
              value={interval}
              onChange={(event) => setInterval(Number(event.target.value))}
            />
          </label>
          <label className="grid gap-2 text-sm">
            Mode
            <select
              className="h-9 rounded-md border border-input bg-background px-2"
              value={mode}
              onChange={(event) =>
                setMode(event.target.value === 'SECTIONS' ? 'SECTIONS' : 'WHOLE_PAGE')
              }
            >
              <option value="WHOLE_PAGE">Whole page</option>
              <option value="SECTIONS">Selected sections</option>
            </select>
          </label>
          {mode === 'SECTIONS' && (
            <fieldset className="max-h-36 space-y-2 overflow-auto">
              <legend className="text-sm font-medium">Sections</legend>
              {sections
                .flatMap((section) => (section.key ? [{ ...section, key: section.key }] : []))
                .map((section) => (
                  <label key={section.key} className="flex items-center gap-2 text-sm">
                    <input
                      type="checkbox"
                      checked={keys.includes(section.key)}
                      onChange={() =>
                        setKeys((current) =>
                          current.includes(section.key)
                            ? current.filter((key) => key !== section.key)
                            : [...current, section.key],
                        )
                      }
                    />
                    {section.title || section.key}
                  </label>
                ))}
            </fieldset>
          )}
          <label className="flex items-center gap-2 text-sm">
            <input
              type="checkbox"
              checked={notify}
              onChange={(event) => setNotify(event.target.checked)}
            />
            Notify on change
          </label>
          {error && (
            <p role="alert" className="text-sm text-rose">
              {error}
            </p>
          )}
          <DialogFooter>
            <Button type="button" variant="ghost" onClick={close} disabled={busy}>
              Cancel
            </Button>
            <Button type="submit" disabled={busy || (mode === 'SECTIONS' && !keys.length)}>
              Save changes
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}
