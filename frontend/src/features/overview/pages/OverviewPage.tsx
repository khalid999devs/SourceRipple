import { useQueries, useQuery } from '@tanstack/react-query';
import { Link } from 'react-router';

import { DataState } from '@/components/shared/data/DataState';
import { RelativeTime } from '@/components/shared/data/RelativeTime';
import { Button } from '@/components/ui/form/button';
import { useMe } from '@/features/auth/api';
import { organizationProjects, projectSummary, projectWatches } from '@/features/projects/api';
import { usePreferencesStore } from '@/stores/preferences-store';

import { getRecentChanges, overviewKeys } from '../api';
import { ProjectRows } from '../components/ProjectRows';
import { RecentChanges } from '../components/RecentChanges';
import { SourceHealth } from '../components/SourceHealth';

const MAX_ROWS = 8;

function greeting(hour: number) {
  if (hour < 12) return 'Good morning';
  if (hour < 18) return 'Good afternoon';
  return 'Good evening';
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
  const activeProjects = (projects.data ?? []).filter((entry) => entry.id && !entry.archivedAt);
  const selected = activeProjects.some((entry) => entry.id === project) ? project : null;
  const visible = selected
    ? activeProjects.filter((entry) => entry.id === selected)
    : activeProjects;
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
    .slice(0, MAX_ROWS);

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
  const fresh = ids.reduce(
    (total, id) => total + (summaryById.get(id)?.impactsByStatus?.NEW ?? 0),
    0,
  );
  const firstName = me?.user?.displayName?.split(/\s+/)[0] ?? '';
  const ready = summaryReady && watchReady && Boolean(changes.data);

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

  const stats = [
    { label: 'Open impacts', value: open, note: fresh ? `${fresh} new` : 'none new' },
    {
      label: 'Watched sources',
      value: new Set(allWatches.map((watch) => watch.sourceId)).size,
      note: failing ? `${failing} failing` : 'all healthy',
    },
    { label: 'Changes · 7 days', value: changes.data?.count ?? 0, note: 'across projects' },
    { label: 'Projects', value: visible.length, note: selected ? 'filtered' : 'active' },
  ];

  return (
    <div className="flex flex-1 flex-col lg:flex-row">
      <div className="min-w-0 flex-1 space-y-8 px-4 py-5 lg:px-8 lg:py-6">
        <header>
          <h1 className="text-[22px] font-semibold tracking-[-0.02em]">
            {greeting(new Date().getHours())}
            {firstName && `, ${firstName}`}
          </h1>
          <p className="mt-1.5 text-[13.5px] text-muted-foreground">
            {!ready
              ? 'Loading your workspace.'
              : open
                ? `${open} open ${open === 1 ? 'impact needs' : 'impacts need'} review.`
                : 'Nothing needs review right now.'}
            {last && (
              <>
                {' '}
                Last check <RelativeTime at={last} />.
              </>
            )}
          </p>
        </header>

        <dl className="grid grid-cols-2 overflow-hidden rounded-[10px] border bg-background md:grid-cols-4">
          {stats.map((stat, index) => (
            <div
              key={stat.label}
              className={`px-[18px] py-4 ${index ? 'border-l' : ''} ${index === 2 ? 'max-md:border-t max-md:border-l-0' : ''} ${index === 3 ? 'max-md:border-t' : ''}`}
            >
              <dt className="text-[12.5px] text-muted-foreground">{stat.label}</dt>
              <dd className="mt-1.5 flex items-baseline gap-2">
                <span className="text-2xl font-medium tracking-[-0.02em]">
                  {ready ? stat.value : '–'}
                </span>
                <span className="text-xs text-subtle">{ready ? stat.note : ''}</span>
              </dd>
            </div>
          ))}
        </dl>

        <section>
          <header className="mb-2 flex items-baseline gap-2 text-[13px]">
            <h2 className="font-medium">Projects</h2>
            <span className="text-subtle">{visible.length}</span>
            <Link
              to="/app/projects"
              className="ml-auto text-muted-foreground transition-colors duration-150 hover:text-foreground"
            >
              View all
            </Link>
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
            <ProjectRows
              rows={cards.map((entry) => ({
                id: entry.id ?? '',
                name: entry.name ?? '',
                summary: summaryById.get(entry.id ?? ''),
              }))}
            />
          )}
        </section>

        <section>
          <header className="mb-2 flex items-baseline gap-2 text-[13px]">
            <h2 className="font-medium">Recent changes</h2>
            <span className="text-subtle">{recent.length}</span>
            <Link
              to="/app/changes"
              className="ml-auto text-muted-foreground transition-colors duration-150 hover:text-foreground"
            >
              Open changes
            </Link>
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
            <p className="border-t border-hairline py-5 text-[13px] text-muted-foreground">
              Changes will appear here after a watched page updates.
            </p>
          ) : (
            <RecentChanges changes={recent} />
          )}
        </section>
      </div>

      <aside className="border-t px-4 py-6 sm:px-6 lg:w-[340px] lg:shrink-0 lg:border-t-0 lg:border-l">
        {watchReady ? (
          <SourceHealth watches={allWatches} latest={recent[0]} />
        ) : (
          <DataState kind="loading" />
        )}
      </aside>
    </div>
  );
}
