import { useQueries, useQuery } from '@tanstack/react-query';
import { ArrowRight } from 'lucide-react';
import { Link } from 'react-router';

import { DataState } from '@/components/shared/data/DataState';
import { RelativeTime } from '@/components/shared/data/RelativeTime';
import { StatusBadge } from '@/components/shared/data/StatusBadge';
import { Button } from '@/components/ui/form/button';
import { useMe } from '@/features/auth/api';
import { organizationProjects, projectSummary, projectWatches } from '@/features/projects/api';
import { api } from '@/lib/api/client';
import type { components } from '@/lib/api/schema';
import { usePreferencesStore } from '@/stores/preferences-store';

const WEEK = 7 * 24 * 60 * 60 * 1_000;
type Change = components['schemas']['Summary'];

function changeUrl(change: Change & { projectId: string }) {
  return `/app/changes/${change.changeId}?project=${change.projectId}`;
}

function getRecentChanges(ids: string[]) {
  const cutoff = Date.now() - WEEK;
  return Promise.all(
    ids.map(async (projectId) => {
      const items: Change[] = [];
      for (let page = 0, totalPages = 1; page < totalPages; page += 1) {
        const { data } = await api.GET('/api/v1/projects/{projectId}/changes', {
          params: { path: { projectId }, query: { page, size: 100 } },
        });
        const batch = data?.items ?? [];
        items.push(...batch);
        totalPages = data?.totalPages ?? 0;
        if (!batch.length || Date.parse(batch.at(-1)?.occurredAt ?? '') < cutoff) break;
      }
      return items.map((change) => ({ ...change, projectId }));
    }),
  ).then((lists) => {
    const changes = Array.from(
      new Map(
        lists
          .flat()
          .filter((change) => change.changeId)
          .map((change) => [change.changeId, change]),
      ).values(),
    ).sort((left, right) => Date.parse(right.occurredAt ?? '') - Date.parse(left.occurredAt ?? ''));
    return {
      recent: changes.slice(0, 5),
      count: changes.filter((change) => Date.parse(change.occurredAt ?? '') >= cutoff).length,
    };
  });
}

export function OverviewPage() {
  const { data: me } = useMe();
  const organization = usePreferencesStore((state) => state.activeOrganizationId);
  const project = usePreferencesStore((state) => state.activeProjectId);
  const organizationId =
    me?.organizations?.find((item) => item.id === organization)?.id ??
    me?.organizations?.[0]?.id ??
    '';
  const projects = useQuery(organizationProjects(organizationId));
  const selected = projects.data?.some((entry) => entry.id === project) ? project : null;
  const ids = (projects.data ?? [])
    .filter((entry) => !entry.archivedAt && (!selected || entry.id === selected))
    .flatMap((entry) => (entry.id ? [entry.id] : []));
  const summaries = useQueries({ queries: ids.map(projectSummary) });
  const watches = useQueries({ queries: ids.map(projectWatches) });
  const changes = useQuery({
    queryKey: ['overview', 'changes', ids],
    enabled: projects.isSuccess,
    queryFn: () => getRecentChanges(ids),
  });
  const recent = changes.data?.recent ?? [];
  const mostRecent = recent[0];
  const changeId = mostRecent?.changeId ?? '';
  const impactsUrl = `/app/impacts?change=${changeId}`;
  const latest = useQuery({
    queryKey: ['overview', 'change', changeId],
    enabled: Boolean(changeId),
    queryFn: async () =>
      (await api.GET('/api/v1/changes/{id}', { params: { path: { id: changeId } } })).data ?? null,
  });
  const summaryReady = projects.isSuccess && summaries.every((query) => query.isSuccess);
  const watchReady = projects.isSuccess && watches.every((query) => query.isSuccess);
  const fresh = summaries.reduce(
    (total, query) => total + (query.data?.impactsByStatus?.NEW ?? 0),
    0,
  );
  const open =
    fresh +
    summaries.reduce(
      (total, query) => total + (query.data?.impactsByStatus?.INVESTIGATING ?? 0),
      0,
    );
  const last = summaries
    .map((query) => query.data?.lastCheckAt)
    .filter((time): time is string => Boolean(time))
    .sort()
    .at(-1);
  const active = watches
    .flatMap((query) => query.data ?? [])
    .filter((watch) => watch.status === 'ACTIVE').length;
  const failing = new Set(
    watches
      .flatMap((query) => query.data ?? [])
      .filter((watch) => watch.lastErrorCode)
      .map((watch) => watch.sourceId),
  ).size;
  const section = latest.data?.sections?.[0];
  const affected = latest.data?.affectedDependencies ?? [];

  if (projects.isPending) return <DataState kind="loading" />;
  if (projects.isError)
    return (
      <DataState
        kind="error"
        title="Couldn't load overview"
        detail={projects.error.message}
        onRetry={() => void projects.refetch()}
      />
    );

  return (
    <div className="mx-auto w-full max-w-[1440px] space-y-6 p-4 sm:p-6">
      <header className="flex flex-wrap items-end justify-between gap-3">
        <div>
          <h1 className="text-[22px] font-semibold">Overview</h1>
          {summaryReady && changes.data && (
            <p className="mt-1 text-sm text-muted-foreground">
              {open} open impacts · {fresh} new · {changes.data.count}{' '}
              {changes.data.count === 1 ? 'change' : 'changes'} in 7 days
            </p>
          )}
        </div>
        {last && (
          <div className="font-mono text-xs text-muted-foreground">
            Monitoring · last check <RelativeTime at={last} />
          </div>
        )}
      </header>
      <section className="grid grid-cols-2 gap-3 sm:grid-cols-4">
        {[
          {
            title: 'Open impacts',
            count: summaryReady ? open : '—',
            tone: open ? 'bg-ember' : 'bg-card',
          },
          {
            title: 'Changes · 7 days',
            count: changes.data?.count ?? '—',
            tone: changes.data?.count ? 'bg-flame' : 'bg-card',
          },
          { title: 'Active watches', count: watchReady ? active : '—', tone: 'bg-card' },
          {
            title: 'Failing sources',
            count: watchReady ? failing : '—',
            tone: failing ? 'bg-card text-rose' : 'bg-card',
          },
        ].map(({ title, count, tone }) => (
          <div key={title} className={`rounded-xl p-4 ${tone}`}>
            <h2 className="text-sm opacity-75">{title}</h2>
            <p className="mt-3 text-3xl font-semibold tabular-nums">{count}</p>
          </div>
        ))}
      </section>
      {changes.isError ? (
        <DataState
          kind="error"
          title="Couldn't load changes"
          detail={changes.error.message}
          onRetry={() => void changes.refetch()}
        />
      ) : changes.isPending ? (
        <DataState kind="loading" />
      ) : !mostRecent ? (
        <DataState
          kind="empty"
          title="No changes yet"
          detail="Changes will appear here after a watched page updates."
        />
      ) : (
        <>
          <section className="overflow-hidden rounded-xl border bg-card">
            <header className="flex flex-wrap items-center justify-between gap-2 border-b px-4 py-3">
              <h2 className="text-sm font-semibold">Latest change</h2>
              <div className="flex gap-2">
                <Button asChild variant="secondary" size="sm">
                  <Link to={changeUrl(mostRecent)}>Open change</Link>
                </Button>
                {affected.length > 0 && (
                  <Button asChild size="sm">
                    <Link to={impactsUrl}>
                      Review {affected.length} {affected.length === 1 ? 'impact' : 'impacts'}
                    </Link>
                  </Button>
                )}
              </div>
            </header>
            {latest.isPending ? (
              <DataState kind="loading" />
            ) : latest.isError ? (
              <DataState
                kind="error"
                title="Couldn't load evidence"
                detail={latest.error.message}
                onRetry={() => void latest.refetch()}
              />
            ) : (
              <div className="grid gap-4 p-4 lg:grid-cols-[minmax(0,2fr)_minmax(0,1fr)]">
                <div className="min-w-0 space-y-2">
                  <div className="truncate text-sm font-medium">
                    {latest.data?.change?.canonicalUrl}{' '}
                    {section?.key && (
                      <span className="font-mono text-xs text-muted-foreground">
                        › {section.key}
                      </span>
                    )}
                  </div>
                  <RelativeTime at={latest.data?.change?.occurredAt} />
                  {section && (
                    <pre className="overflow-x-auto rounded-lg border bg-background p-3 font-mono text-xs whitespace-pre-wrap">
                      {section.diffOps?.map((op, index) =>
                        op.op === 'INSERT' ? (
                          <ins key={index} className="bg-emerald/15 text-emerald no-underline">
                            {op.text}
                          </ins>
                        ) : op.op === 'DELETE' ? (
                          <del key={index} className="bg-rose/15 text-rose">
                            {op.text}
                          </del>
                        ) : (
                          <span key={index}>{op.text}</span>
                        ),
                      )}
                    </pre>
                  )}
                </div>
                {affected.length ? (
                  <ul aria-label="Affected projects" className="space-y-2">
                    {affected.map((item) => (
                      <li key={item.impactId}>
                        <Link
                          to={`${impactsUrl}&selected=${item.impactId}`}
                          className="flex items-center justify-between gap-2 rounded-lg bg-surface-2 p-3 text-sm transition-colors hover:bg-surface-3"
                        >
                          <span>
                            {item.projectName}
                            <span className="block text-xs text-muted-foreground">
                              {item.displayName}
                            </span>
                          </span>
                          {item.reviewStatus && <StatusBadge status={item.reviewStatus} />}
                        </Link>
                      </li>
                    ))}
                  </ul>
                ) : (
                  <p className="self-center text-sm text-muted-foreground">
                    No other project depends on this section.
                  </p>
                )}
              </div>
            )}
          </section>
          <section className="rounded-xl border bg-card">
            <header className="flex items-center justify-between border-b px-4 py-3">
              <h2 className="text-sm font-semibold">Recent changes</h2>
              <Button asChild variant="ghost" size="sm">
                <Link to="/app/changes">
                  View all
                  <ArrowRight aria-hidden />
                </Link>
              </Button>
            </header>
            <ul className="divide-y">
              {recent.map((item) => (
                <li
                  key={item.changeId}
                  className="flex items-center justify-between gap-2 px-4 py-3 text-sm"
                >
                  <Link className="truncate hover:text-primary" to={changeUrl(item)}>
                    {item.canonicalUrl}
                  </Link>
                  <RelativeTime at={item.occurredAt} />
                </li>
              ))}
            </ul>
          </section>
        </>
      )}
    </div>
  );
}
