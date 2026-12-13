import { useQueries, useQuery } from '@tanstack/react-query';
import { Ellipsis, Plus, Search } from 'lucide-react';
import { useState } from 'react';
import { Link } from 'react-router';

import { DataState } from '@/components/shared/data/DataState';
import { RelativeTime } from '@/components/shared/data/RelativeTime';
import { StatusBadge } from '@/components/shared/data/StatusBadge';
import { Badge } from '@/components/ui/display/badge';
import { Button } from '@/components/ui/form/button';
import { Input } from '@/components/ui/form/input';
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuTrigger,
} from '@/components/ui/overlay/dropdown-menu';
import { useMe } from '@/features/auth/api';
import { organizationProjects, projectSummary, projectWatches } from '@/features/projects/api';
import { ProjectEditor } from '@/features/projects/components/ProjectEditor';
import type { components } from '@/lib/api/schema';
import { hasRole } from '@/lib/roles';
import { usePreferencesStore } from '@/stores/preferences-store';

export function ProjectsPage() {
  const { data: me } = useMe();
  const active = usePreferencesStore((state) => state.activeOrganizationId);
  const organizationId =
    me?.organizations?.find((item) => item.id === active)?.id ?? me?.organizations?.[0]?.id ?? '';
  const maintainer = hasRole(me?.roles, 'MAINTAINER');
  const projects = useQuery(organizationProjects(organizationId));
  const summaries = useQueries({
    queries: (projects.data ?? []).map((project) => projectSummary(project.id ?? '')),
  });
  const [search, setSearch] = useState('');
  const [archived, setArchived] = useState(false);
  const [editor, setEditor] = useState<{
    mode: 'create' | 'edit' | 'archive';
    project?: components['schemas']['ProjectResponse'];
  }>();
  const matching = (projects.data ?? []).filter(
    (project) =>
      Boolean(project.archivedAt) === archived &&
      [project.name, project.slug, project.description].some((value) =>
        value?.toLowerCase().includes(search.trim().toLowerCase()),
      ),
  );
  const totalWatches = summaries.every((query) => query.isSuccess)
    ? summaries.reduce((total, query) => total + (query.data?.watchCount ?? 0), 0)
    : null;
  const open = summaries.every((query) => query.isSuccess)
    ? summaries.reduce(
        (total, query) =>
          total +
          (query.data?.impactsByStatus?.NEW ?? 0) +
          (query.data?.impactsByStatus?.INVESTIGATING ?? 0),
        0,
      )
    : null;

  return (
    <div className="mx-auto w-full max-w-[1440px] space-y-6 px-4 py-5 lg:px-8 lg:py-6">
      <header className="flex flex-wrap items-end justify-between gap-3">
        <div>
          <h1 className="text-[22px] font-semibold">Projects</h1>
          <p className="mt-1 text-sm text-muted-foreground">
            {projects.data ? `${projects.data.length} projects` : ''}
            {totalWatches != null && projects.data
              ? ` · ${totalWatches} watches · ${open} open impacts`
              : ''}
          </p>
        </div>
        {maintainer && (
          <Button variant="secondary" onClick={() => setEditor({ mode: 'create' })}>
            <Plus aria-hidden />
            New project
          </Button>
        )}
      </header>
      <div className="flex flex-wrap items-center gap-2">
        <label className="relative">
          <Search className="absolute top-2.5 left-3 size-4 text-muted-foreground" aria-hidden />
          <Input
            value={search}
            aria-label="Filter projects"
            placeholder="Filter projects"
            className="pl-9"
            onChange={(event) => setSearch(event.target.value)}
          />
        </label>
        <div className="flex rounded-md border bg-surface-2 p-0.5" aria-label="Project state">
          {['Active', 'Archived'].map((label, index) => (
            <Button
              key={label}
              size="sm"
              variant={(index === 1) === archived ? 'secondary' : 'ghost'}
              aria-pressed={(index === 1) === archived}
              onClick={() => setArchived(index === 1)}
            >
              {label}
            </Button>
          ))}
        </div>
      </div>
      {projects.isPending ? (
        <DataState kind="loading" />
      ) : projects.isError ? (
        <DataState
          kind="error"
          title="Couldn't load projects"
          detail={projects.error.message}
          onRetry={() => void projects.refetch()}
        />
      ) : matching.length === 0 ? (
        <DataState
          kind="empty"
          title={archived ? 'No archived projects' : 'No projects found'}
          detail={search ? 'Try a different search.' : 'Projects will appear here.'}
        />
      ) : (
        <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
          {matching.map(
            (project) =>
              project.id && (
                <ProjectCard
                  key={project.id}
                  project={project}
                  canEdit={maintainer && !archived}
                  onAction={(mode) => setEditor({ mode, project })}
                />
              ),
          )}
        </div>
      )}
      {editor && (
        <ProjectEditor
          {...editor}
          organizationId={organizationId}
          onClose={() => setEditor(undefined)}
        />
      )}
    </div>
  );
}

function ProjectCard({
  project,
  canEdit,
  onAction,
}: {
  project: components['schemas']['ProjectResponse'];
  canEdit: boolean;
  onAction: (mode: 'edit' | 'archive') => void;
}) {
  const summary = useQuery(projectSummary(project.id ?? ''));
  const watches = useQuery(projectWatches(project.id ?? ''));
  const open =
    (summary.data?.impactsByStatus?.NEW ?? 0) + (summary.data?.impactsByStatus?.INVESTIGATING ?? 0);
  return (
    <article className="flex min-w-0 flex-col rounded-xl border bg-card p-4">
      <div className="flex items-start justify-between gap-2">
        <div>
          <Link to={`/app/projects/${project.id}`} className="font-semibold hover:text-primary">
            {project.name}
          </Link>
          <p className="mt-1 font-mono text-xs text-subtle">{project.slug}</p>
        </div>
        {canEdit && (
          <DropdownMenu>
            <DropdownMenuTrigger asChild>
              <Button variant="ghost" size="icon" aria-label={`Actions for ${project.name}`}>
                <Ellipsis />
              </Button>
            </DropdownMenuTrigger>
            <DropdownMenuContent align="end">
              <DropdownMenuItem onSelect={() => onAction('edit')}>Edit project</DropdownMenuItem>
              <DropdownMenuItem onSelect={() => onAction('archive')} className="text-rose">
                Archive project
              </DropdownMenuItem>
            </DropdownMenuContent>
          </DropdownMenu>
        )}
      </div>
      <p className="my-3 text-sm text-muted-foreground">{project.description}</p>
      {summary.data && (
        <p className="text-xs text-muted-foreground">
          {summary.data.watchCount ?? 0} {summary.data.watchCount === 1 ? 'watch' : 'watches'} ·{' '}
          <span className={open ? 'text-amber' : ''}>{open} open</span> ·{' '}
          {summary.data.failingSources ?? 0} failing ·{' '}
          <RelativeTime at={summary.data.lastCheckAt} />
        </p>
      )}
      <ul className="mt-4 divide-y border-t">
        {watches.data?.slice(0, 3).map((watch) => (
          <li key={watch.watchId} className="flex items-center gap-2 py-2 text-xs">
            <Link
              className="min-w-0 flex-1 truncate hover:text-primary"
              to={`/app/watches/${watch.watchId}`}
            >
              {watch.name ?? watch.canonicalUrl}
            </Link>
            {watch.status === 'ERROR' ? (
              <StatusBadge status="FAILED" />
            ) : (
              <Badge variant="tag">
                {watch.mode === 'SECTIONS'
                  ? `Sections · ${watch.sectionKeys?.length ?? 0}`
                  : 'Whole page'}
              </Badge>
            )}
            <RelativeTime at={watch.lastCheckedAt} />
          </li>
        ))}
      </ul>
    </article>
  );
}
