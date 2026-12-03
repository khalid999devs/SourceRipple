import { useQueries, useQuery } from '@tanstack/react-query';
import { ArrowRight } from 'lucide-react';
import { Link } from 'react-router';

import { DataState } from '@/components/shared/data/DataState';
import { RelativeTime } from '@/components/shared/data/RelativeTime';
import { Button } from '@/components/ui/form/button';
import { useMe } from '@/features/auth/api';
import { organizationProjects, projectSummary, projectWatches } from '@/features/projects/api';
import { usePreferencesStore } from '@/stores/preferences-store';

import { changeUrl, getRecentChanges, overviewKeys } from '../api';
import { ProjectCard } from '../components/ProjectCard';
import { SourceHealth } from '../components/SourceHealth';

const MAX_CARDS = 6;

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
  const visible = (projects.data ?? []).filter(
    (entry) => entry.id && !entry.archivedAt && (!selected || entry.id === selected),
  );
  const ids = visible.map((entry) => entry.id ?? '');
  const summaries = useQueries({ queries: ids.map(projectSummary) });
  const watches = useQueries({ queries: ids.map(projectWatches) });
  const changes = useQuery({
    queryKey: overviewKeys.changes(ids),
    enabled: projects.isSuccess,
    queryFn: () => getRecentChanges(ids),
  });

  const summaryById = new Map(ids.map((id, index) => [id, summaries[index]?.data]));
  const openFor = (id: string) => {
    const counts = summaryById.get(id)?.impactsByStatus;
    return (counts?.NEW ?? 0) + (counts?.INVESTIGATING ?? 0);
  };
  const cards = [...visible]
    .sort((left, right) => openFor(right.id ?? '') - openFor(left.id ?? ''))
    .slice(0, MAX_CARDS);

  const summaryReady = projects.isSuccess && summaries.every((query) => query.isSuccess);
  const watchReady = projects.isSuccess && watches.every((query) => query.isSuccess);
  const open = ids.reduce((total, id) => total + openFor(id), 0);
  const allWatches = watches.flatMap((query) => query.data ?? []);
  const failing = new Set(
    allWatches.filter((watch) => watch.lastErrorCode).map((watch) => watch.sourceId),
  ).size;
  const last = summaries
    .map((query) => query.data?.lastCheckAt)
    .filter((time): time is string => Boolean(time))
    .sort()
    .at(-1);
  const recent = changes.data?.recent ?? [];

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
          {summaryReady && watchReady && changes.data && (
            <p className="mt-1 text-sm text-muted-foreground">
              {open} open {open === 1 ? 'impact' : 'impacts'} · {changes.data.count}{' '}
              {changes.data.count === 1 ? 'change' : 'changes'} in 7 days · {failing} failing{' '}
              {failing === 1 ? 'source' : 'sources'}
            </p>
          )}
        </div>
        {last && (
          <div className="text-xs text-muted-foreground">
            Monitoring · last check <RelativeTime at={last} />
          </div>
        )}
      </header>

      {cards.length === 0 ? (
        <DataState
          kind="empty"
          title="No projects yet"
          detail="Create a project, then watch the pages it depends on."
          action={
            <Button asChild size="sm">
              <Link to="/app/projects">Go to projects</Link>
            </Button>
          }
        />
      ) : (
        <section aria-label="Projects" className="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
          {cards.map((entry) => (
            <ProjectCard
              key={entry.id}
              id={entry.id ?? ''}
              name={entry.name ?? ''}
              summary={summaryById.get(entry.id ?? '')}
              latest={changes.data?.latestByProject.get(entry.id ?? '')}
            />
          ))}
        </section>
      )}

      <div className="grid gap-4 lg:grid-cols-[minmax(0,1.6fr)_minmax(0,1fr)]">
        <section className="rounded-xl bg-card">
          <header className="flex items-center justify-between px-5 py-4">
            <h2 className="text-sm font-semibold">Recent changes</h2>
            <Button asChild variant="ghost" size="sm">
              <Link to="/app/changes">
                View all
                <ArrowRight aria-hidden />
              </Link>
            </Button>
          </header>
          {changes.isError ? (
            <DataState
              kind="error"
              title="Couldn't load changes"
              detail={changes.error.message}
              onRetry={() => void changes.refetch()}
            />
          ) : changes.isPending ? (
            <DataState kind="loading" />
          ) : recent.length === 0 ? (
            <p className="border-t px-5 py-6 text-sm text-muted-foreground">
              Changes will appear here after a watched page updates.
            </p>
          ) : (
            <ul>
              {recent.map((item) => (
                <li key={item.changeId} className="border-t">
                  <Link
                    to={changeUrl(item)}
                    className="flex items-center justify-between gap-3 px-5 py-3 text-sm transition-colors hover:bg-surface-2"
                  >
                    <span className="flex min-w-0 items-center gap-3">
                      <span aria-hidden className="size-2 shrink-0 rounded-full bg-brand" />
                      <span className="truncate">{item.canonicalUrl}</span>
                    </span>
                    <RelativeTime at={item.occurredAt} />
                  </Link>
                </li>
              ))}
            </ul>
          )}
        </section>

        {watchReady ? <SourceHealth watches={allWatches} /> : <DataState kind="loading" />}
      </div>
    </div>
  );
}
