import { useQueries, useQuery } from '@tanstack/react-query';
import { Plus, Search } from 'lucide-react';
import { useState } from 'react';
import { Link } from 'react-router';

import { DataState } from '@/components/shared/data/DataState';
import { RelativeTime } from '@/components/shared/data/RelativeTime';
import { StatusBadge } from '@/components/shared/data/StatusBadge';
import { Badge } from '@/components/ui/display/badge';
import { Button } from '@/components/ui/form/button';
import { Input } from '@/components/ui/form/input';
import { useMe } from '@/features/auth/api';
import { organizationProjects, projectWatches } from '@/features/projects/api';
import { hasRole } from '@/lib/roles';
import { usePreferencesStore } from '@/stores/preferences-store';

export function WatchesPage() {
  const { data: me } = useMe();
  const activeOrg = usePreferencesStore((state) => state.activeOrganizationId);
  const activeProject = usePreferencesStore((state) => state.activeProjectId);
  const organizationId =
    me?.organizations?.find((item) => item.id === activeOrg)?.id ??
    me?.organizations?.[0]?.id ??
    '';
  const projects = useQuery(organizationProjects(organizationId));
  const scoped = (projects.data ?? []).filter((project) => !project.archivedAt && project.id);
  const selected = scoped.some((project) => project.id === activeProject) ? activeProject : null;
  const watches = useQueries({
    queries: scoped
      .filter((project) => !selected || project.id === selected)
      .map((project) => projectWatches(project.id ?? '')),
  });
  const [filter, setFilter] = useState('');
  const needle = filter.trim().toLowerCase();
  const rows = watches
    .flatMap((entry) => entry.data ?? [])
    .filter(
      (watch) =>
        !needle ||
        watch.name?.toLowerCase().includes(needle) ||
        watch.canonicalUrl?.toLowerCase().includes(needle),
    );
  const failed = watches.find((query) => query.isError);
  const canEdit = hasRole(me?.roles, 'MAINTAINER');

  return (
    <div className="mx-auto w-full max-w-[1440px] space-y-6 px-4 py-5 lg:px-8 lg:py-6">
      <header className="flex flex-wrap items-center justify-between gap-3">
        <h1 className="text-[22px] font-semibold">Sources</h1>
        {canEdit && (
          <Button asChild variant="secondary">
            <Link to={selected ? `/app/watches/new?project=${selected}` : '/app/watches/new'}>
              <Plus aria-hidden />
              New watch
            </Link>
          </Button>
        )}
      </header>
      <label className="relative inline-block">
        <Search className="absolute top-2.5 left-3 size-4 text-muted-foreground" aria-hidden />
        <Input
          value={filter}
          aria-label="Filter by name or URL"
          placeholder="Filter by name or URL"
          className="pl-9"
          onChange={(event) => setFilter(event.target.value)}
        />
      </label>
      {projects.isPending || watches.some((query) => query.isPending) ? (
        <DataState kind="loading" />
      ) : projects.isError || failed ? (
        <DataState
          kind="error"
          title="Couldn't load sources"
          detail={
            projects.error?.message ?? failed?.error?.message ?? 'The server did not respond.'
          }
          onRetry={() => {
            if (projects.isError) void projects.refetch();
            else void failed?.refetch();
          }}
        />
      ) : rows.length === 0 ? (
        <DataState
          kind="empty"
          title="No watches found"
          detail={
            needle ? 'Try a different search.' : 'Watches will appear here after they are created.'
          }
        />
      ) : (
        <ul className="divide-y rounded-xl border bg-card">
          {rows.map((watch) => (
            <li key={watch.watchId} className="flex flex-wrap items-center gap-3 px-4 py-3">
              <Link
                to={`/app/watches/${watch.watchId}`}
                className="min-w-0 flex-1 basis-48 text-sm hover:text-primary"
              >
                <span className="block truncate font-medium">
                  {watch.name ?? watch.canonicalUrl}
                </span>
                <span className="block truncate font-mono text-xs text-muted-foreground">
                  {watch.canonicalUrl}
                </span>
              </Link>
              <Badge variant="tag">
                {watch.mode === 'SECTIONS'
                  ? `Sections · ${watch.sectionKeys?.length ?? 0}`
                  : 'Whole page'}
              </Badge>
              {watch.status && <StatusBadge status={watch.status} />}
              <span className="w-16 shrink-0 text-right text-xs">
                <RelativeTime at={watch.lastCheckedAt} />
              </span>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}
