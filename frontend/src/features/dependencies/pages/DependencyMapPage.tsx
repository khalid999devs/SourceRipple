import { useMutation, useQueries, useQuery, useQueryClient } from '@tanstack/react-query';
import { Ellipsis, Plus, Table2, Waypoints } from 'lucide-react';
import { lazy, Suspense, useState } from 'react';
import { Link, useSearchParams } from 'react-router';

import { features } from '@/app/features';
import { DataState } from '@/components/shared/data/DataState';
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
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuTrigger,
} from '@/components/ui/overlay/dropdown-menu';
import { useMe } from '@/features/auth/api';
import { changesKeys } from '@/features/changes/api';
import { impactsKeys, isOpenImpact, projectImpacts } from '@/features/impacts/api';
import { projectsKeys, projectWatches } from '@/features/projects/api';
import { useProjectScope } from '@/features/projects/useProjectScope';
import { hasRole } from '@/lib/roles';
import { cn } from '@/lib/utils';

import {
  dependenciesKeys,
  dependencyTypes,
  type Dependency,
  projectDependencies,
  removeDependency,
} from '../api';
import { DependencyEditor } from '../components/DependencyEditor';

const selectClass = 'rounded-md border border-input bg-card px-2 py-1.5 text-sm';

// The graph library only downloads when someone opens the graph view.
const DependencyGraph = lazy(() => import('../components/DependencyGraph'));

export function DependencyMapPage() {
  const { projects, activeProjects, projectId } = useProjectScope();
  const [params, setParams] = useSearchParams();
  const { data: me } = useMe();
  const canEdit = hasRole(me?.roles, 'MAINTAINER');
  const formProject = projectId || activeProjects[0]?.id || '';
  const view = features.dependencyGraph && params.get('view') === 'graph' ? 'graph' : 'table';

  function setProject(id: string) {
    setParams({ project: id, ...(view === 'graph' ? { view } : {}) });
  }

  function setView(next: 'table' | 'graph') {
    setParams(
      (before) => {
        const after = new URLSearchParams(before);
        if (next === 'graph') after.set('view', 'graph');
        else after.delete('view');
        return after;
      },
      { replace: true },
    );
  }

  return (
    <section className="mx-auto w-full max-w-[1440px] space-y-4 px-4 py-5 lg:px-8 lg:py-6">
      <header className="flex flex-wrap items-center justify-between gap-3">
        <h1 className="text-[22px] font-semibold">Dependency Map</h1>
        <div className="flex flex-wrap items-center gap-2">
          {features.dependencyGraph && (
            <div className="inline-flex rounded-md border p-0.5">
              <Button
                variant={view === 'table' ? 'secondary' : 'ghost'}
                size="sm"
                aria-pressed={view === 'table'}
                onClick={() => setView('table')}
              >
                <Table2 />
                Table
              </Button>
              <Button
                variant={view === 'graph' ? 'secondary' : 'ghost'}
                size="sm"
                aria-pressed={view === 'graph'}
                onClick={() => setView('graph')}
              >
                <Waypoints />
                Graph
              </Button>
            </div>
          )}
          {canEdit && (
            <Button
              disabled={!formProject}
              onClick={() => setParams({ project: projectId, create: '1' })}
            >
              <Plus />
              New dependency
            </Button>
          )}
        </div>
      </header>
      {projects.isLoading ? (
        <DataState kind="loading" />
      ) : projects.isError ? (
        <DataState
          kind="error"
          title="Could not load projects"
          detail={projects.error.message}
          onRetry={() => void projects.refetch()}
        />
      ) : activeProjects.length ? (
        <DependencyTable
          key={projectId}
          projectId={projectId}
          projects={activeProjects}
          setProject={setProject}
          canEdit={canEdit}
          view={view}
        />
      ) : (
        <DataState
          kind="empty"
          title="No dependencies yet"
          detail="Create a project and add a watch to map a dependency."
        />
      )}
      {canEdit && formProject && params.get('create') === '1' && (
        <NewDependency
          initialProjectId={formProject}
          projects={activeProjects}
          watch={params.get('watch') ?? undefined}
          section={params.get('section') ?? undefined}
          close={() => setProject(projectId)}
        />
      )}
    </section>
  );
}

function NewDependency(props: {
  initialProjectId: string;
  projects: { id?: string; name?: string }[];
  watch?: string;
  section?: string;
  close: () => void;
}) {
  const [projectId, setProject] = useState(props.initialProjectId);
  const watches = useQuery(projectWatches(projectId));

  return (
    <DependencyEditor
      {...props}
      projectId={projectId}
      onProjectChange={setProject}
      watches={watches.data ?? []}
    />
  );
}

interface TableProps {
  projectId: string;
  projects: { id?: string; name?: string }[];
  setProject: (id: string) => void;
  canEdit: boolean;
  view: 'table' | 'graph';
}

function DependencyTable({ projectId, projects, setProject, canEdit, view }: TableProps) {
  const client = useQueryClient();
  const projectIds = projectId ? [projectId] : projects.flatMap((item) => item.id ?? []);
  const deps = useQueries({ queries: projectIds.map(projectDependencies) });
  const watches = useQueries({ queries: projectIds.map(projectWatches) });
  const impactQueries = useQueries({ queries: projectIds.map((id) => projectImpacts(id)) });
  const [search, setSearch] = useState('');
  const [source, setSource] = useState('');
  const [type, setType] = useState('');
  const [open, setOpen] = useState(false);
  const [editing, setEditing] = useState<Dependency>();
  const [deleting, setDeleting] = useState<Dependency>();
  const deletion = useMutation({
    mutationFn: removeDependency,
    onSuccess: async () => {
      await Promise.all([
        client.invalidateQueries({ queryKey: dependenciesKeys.all }),
        client.invalidateQueries({ queryKey: impactsKeys.all }),
        client.invalidateQueries({ queryKey: projectsKeys.all }),
        client.invalidateQueries({ queryKey: changesKeys.all }),
      ]);
      setDeleting(undefined);
    },
  });
  const openImpacts = impactQueries.flatMap((query) => query.data ?? []).filter(isOpenImpact);
  const impactCountsReady = impactQueries.every((query) => query.isSuccess);
  const failed = [...deps, ...watches, ...impactQueries].filter((query) => query.isError);
  const pending = deps.some((query) => query.isLoading);
  const counts = new Map<string, number>();
  for (const impact of openImpacts) {
    if (impact.dependencyId)
      counts.set(impact.dependencyId, (counts.get(impact.dependencyId) ?? 0) + 1);
  }
  const allWatches = watches.flatMap((query) => query.data ?? []);
  const sourceById = new Map(allWatches.map((watch) => [watch.watchId, watch]));
  const projectNames = new Map(projects.map((item) => [item.id, item.name]));
  const term = search.trim().toLowerCase();
  const items = deps
    .flatMap((query) => query.data ?? [])
    .filter((item) => {
      const watch = sourceById.get(item.watchId);
      return (
        (!source || item.watchId === source) &&
        (!type || item.objectType === type) &&
        (!open || counts.has(item.dependencyId ?? '')) &&
        (!term ||
          [
            item.displayName,
            item.externalId,
            item.sectionKey,
            watch?.name,
            watch?.canonicalUrl,
          ].some((value) => value?.toLowerCase().includes(term)))
      );
    });

  return (
    <>
      {impactCountsReady && (
        <p className="text-sm text-muted-foreground">
          {openImpacts.length} open impacts ·{' '}
          {openImpacts.filter((item) => item.reviewStatus === 'NEW').length} new
        </p>
      )}
      <div className="flex flex-wrap items-center gap-2">
        <Input
          className="w-full sm:w-60"
          value={search}
          onChange={(event) => setSearch(event.target.value)}
          aria-label="Search dependencies"
          placeholder="Search dependencies"
        />
        <select
          className={selectClass}
          aria-label="Project"
          value={projectId}
          onChange={(event) => setProject(event.target.value)}
        >
          <option value="">All projects</option>
          {projects.map((item) => (
            <option key={item.id} value={item.id}>
              {item.name}
            </option>
          ))}
        </select>
        <select
          className={selectClass}
          aria-label="Source"
          value={source}
          onChange={(event) => setSource(event.target.value)}
        >
          <option value="">Source</option>
          {allWatches.map((watch) => (
            <option key={watch.watchId} value={watch.watchId}>
              {watch.name ?? watch.canonicalUrl}
            </option>
          ))}
        </select>
        <select
          className={selectClass}
          aria-label="Type"
          value={type}
          onChange={(event) => setType(event.target.value)}
        >
          <option value="">Type</option>
          {Object.entries(dependencyTypes).map(([key, label]) => (
            <option key={key} value={key}>
              {label}
            </option>
          ))}
        </select>
        <Button
          variant={open ? 'secondary' : 'outline'}
          size="sm"
          aria-pressed={open}
          disabled={!impactCountsReady}
          onClick={() => setOpen(!open)}
        >
          Open impacts
        </Button>
        <span className="ml-auto text-xs text-muted-foreground">{items.length} dependencies</span>
      </div>
      {failed.length > 0 && (
        <DataState
          kind="error"
          title="Could not load every project’s data"
          detail="Some dependencies or impact counts may be missing."
          onRetry={() => failed.forEach((query) => void query.refetch())}
        />
      )}
      {pending ? (
        <DataState kind="loading" />
      ) : !items.length ? (
        <DataState
          kind="empty"
          title="No dependencies found"
          detail="Try a different filter or add a dependency."
        />
      ) : view === 'graph' ? (
        <Suspense fallback={<DataState kind="loading" />}>
          <DependencyGraph
            items={items}
            watches={allWatches}
            projects={projects}
            openImpacts={openImpacts}
            onSelect={(dependency) => {
              if (canEdit) setEditing(dependency);
            }}
          />
        </Suspense>
      ) : (
        <div className="relative overflow-x-auto rounded-xl border bg-card">
          <table className="w-full min-w-[44rem] text-left text-sm">
            <thead className="border-b font-mono text-[11px] text-muted-foreground uppercase">
              <tr>
                {['Dependency', 'Project', 'Source', 'Section key', 'Open impacts', 'Actions'].map(
                  (label) => (
                    <th
                      key={label}
                      scope="col"
                      className={cn(
                        'h-9 px-4 font-medium',
                        label === 'Open impacts' && 'text-right',
                      )}
                    >
                      {label === 'Actions' ? <span className="sr-only">{label}</span> : label}
                    </th>
                  ),
                )}
              </tr>
            </thead>
            <tbody className="divide-y">
              {items.map((item) => {
                const watch = sourceById.get(item.watchId);
                const count = counts.get(item.dependencyId ?? '') ?? 0;

                return (
                  <tr key={item.dependencyId}>
                    <td className="px-4 py-3">
                      <div className="font-medium">{item.displayName ?? item.externalId}</div>
                      <div className="text-xs text-muted-foreground">
                        {item.objectType && dependencyTypes[item.objectType]}
                        {item.active === false && ' · Inactive'}
                      </div>
                    </td>
                    <td className="px-4 py-3">{projectNames.get(item.projectId) ?? '—'}</td>
                    <td className="px-4 py-3">
                      {item.watchId ? (
                        <Link className="hover:underline" to={'/app/watches/' + item.watchId}>
                          {watch?.name ?? watch?.canonicalUrl ?? 'View source'}
                        </Link>
                      ) : (
                        '—'
                      )}
                    </td>
                    <td className="max-w-52 px-4 py-3 font-mono text-xs break-all">
                      {item.sectionKey ?? '—'}
                    </td>
                    <td className="px-4 py-3 text-right font-mono">
                      {impactCountsReady ? count : '—'}
                    </td>
                    <td className="px-4 py-3 text-right whitespace-nowrap">
                      {canEdit && item.dependencyId && (
                        <DropdownMenu>
                          <DropdownMenuTrigger asChild>
                            <Button variant="ghost" size="icon" aria-label="Dependency actions">
                              <Ellipsis />
                            </Button>
                          </DropdownMenuTrigger>
                          <DropdownMenuContent align="end">
                            <DropdownMenuItem onSelect={() => setEditing(item)}>
                              Edit
                            </DropdownMenuItem>
                            <DropdownMenuItem
                              onSelect={() => {
                                deletion.reset();
                                setDeleting(item);
                              }}
                            >
                              Delete
                            </DropdownMenuItem>
                          </DropdownMenuContent>
                        </DropdownMenu>
                      )}
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      )}
      {editing?.projectId && (
        <DependencyEditor
          projectId={editing.projectId}
          watches={allWatches.filter((watch) => watch.projectId === editing.projectId)}
          entry={editing}
          close={() => setEditing(undefined)}
        />
      )}
      {deleting && (
        <Dialog
          open
          onOpenChange={(shown) => {
            if (!shown && !deletion.isPending) setDeleting(undefined);
          }}
        >
          <DialogContent>
            <DialogHeader>
              <DialogTitle>Delete dependency</DialogTitle>
              <DialogDescription>
                Delete {deleting.displayName ?? deleting.externalId} from the dependency map?
              </DialogDescription>
            </DialogHeader>
            {deletion.isError && (
              <p role="alert" className="text-sm text-rose">
                {deletion.error.message}
              </p>
            )}
            <DialogFooter>
              <Button
                variant="secondary"
                disabled={deletion.isPending}
                onClick={() => setDeleting(undefined)}
              >
                Cancel
              </Button>
              <Button
                variant="destructive"
                disabled={deletion.isPending || !deleting.dependencyId}
                onClick={() => deletion.mutate(deleting.dependencyId!)}
              >
                Delete
              </Button>
            </DialogFooter>
          </DialogContent>
        </Dialog>
      )}
    </>
  );
}
