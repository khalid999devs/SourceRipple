import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Plus, Table2, Waypoints } from 'lucide-react';
import { useState } from 'react';
import { Link, useSearchParams } from 'react-router';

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
import { useMe } from '@/features/auth/api';
import { isOpenImpact, projectImpacts } from '@/features/impacts/api';
import { projectWatches } from '@/features/projects/api';
import { useProjectScope } from '@/features/projects/useProjectScope';
import { hasRole } from '@/lib/roles';

import {
  dependenciesKeys,
  dependencyTypes,
  type Dependency,
  projectDependencies,
  removeDependency,
} from '../api';
import { DependencyEditor } from '../components/DependencyEditor';

const selectClass = 'rounded-md border bg-card px-2 py-1.5 text-sm';

export function DependencyMapPage() {
  const { projects, project, projectId } = useProjectScope();
  const [params, setParams] = useSearchParams();
  const { data: me } = useMe();
  const canEdit = hasRole(me?.roles, 'MAINTAINER');

  function setProject(id: string) {
    setParams(id ? { project: id } : {});
  }

  return (
    <section className="space-y-5">
      <header className="flex flex-wrap items-center justify-between gap-3">
        <h1 className="text-2xl font-semibold">Dependency Map</h1>
        <div className="flex flex-wrap items-center gap-2">
          <div className="inline-flex rounded-md border p-0.5">
            <Button variant="secondary" size="sm" aria-pressed="true">
              <Table2 />
              Table
            </Button>
            <Button variant="ghost" size="sm" disabled>
              <Waypoints />
              Graph
            </Button>
          </div>
          {canEdit && (
            <Button
              disabled={!projectId}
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
      ) : projectId ? (
        <DependencyTable
          key={projectId}
          projectId={projectId}
          projectName={project?.name}
          projects={projects.data ?? []}
          setProject={setProject}
          canEdit={canEdit}
        />
      ) : (
        <DataState
          kind="empty"
          title="No dependencies yet"
          detail="Create a project and add a watch to map a dependency."
        />
      )}
      {canEdit && projectId && params.get('create') === '1' && (
        <NewDependency
          projectId={projectId}
          watch={params.get('watch') ?? undefined}
          section={params.get('section') ?? undefined}
          close={() => setProject(projectId)}
        />
      )}
    </section>
  );
}

function NewDependency(props: {
  projectId: string;
  watch?: string;
  section?: string;
  close: () => void;
}) {
  const watches = useQuery(projectWatches(props.projectId));

  return <DependencyEditor {...props} watches={watches.data ?? []} />;
}

interface TableProps {
  projectId: string;
  projectName?: string;
  projects: { id?: string; name?: string }[];
  setProject: (id: string) => void;
  canEdit: boolean;
}

function DependencyTable({ projectId, projectName, projects, setProject, canEdit }: TableProps) {
  const client = useQueryClient();
  const deps = useQuery(projectDependencies(projectId));
  const watches = useQuery(projectWatches(projectId));
  const impactQuery = useQuery(projectImpacts(projectId));
  const [search, setSearch] = useState('');
  const [source, setSource] = useState('');
  const [type, setType] = useState('');
  const [open, setOpen] = useState(false);
  const [editing, setEditing] = useState<Dependency>();
  const [deleting, setDeleting] = useState<Dependency>();
  const deletion = useMutation({
    mutationFn: removeDependency,
    onSuccess: async () => {
      await client.invalidateQueries({ queryKey: dependenciesKeys.project(projectId) });
      setDeleting(undefined);
    },
  });
  const openImpacts = (impactQuery.data ?? []).filter(isOpenImpact);
  const counts = new Map<string, number>();
  for (const impact of openImpacts) {
    if (impact.dependencyId)
      counts.set(impact.dependencyId, (counts.get(impact.dependencyId) ?? 0) + 1);
  }
  const sourceById = new Map(watches.data?.map((watch) => [watch.watchId, watch]));
  const term = search.trim().toLowerCase();
  const items = (deps.data ?? []).filter((item) => {
    const watch = sourceById.get(item.watchId);
    return (
      (!source || item.watchId === source) &&
      (!type || item.objectType === type) &&
      (!open || counts.has(item.dependencyId ?? '')) &&
      (!term ||
        [item.displayName, item.externalId, item.sectionKey, watch?.name, watch?.canonicalUrl].some(
          (value) => value?.toLowerCase().includes(term),
        ))
    );
  });

  return (
    <>
      {impactQuery.isSuccess && (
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
          {watches.data?.map((watch) => (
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
          disabled={!impactQuery.isSuccess}
          onClick={() => setOpen(!open)}
        >
          Open impacts
        </Button>
        <span className="ml-auto text-xs text-muted-foreground">{items.length} dependencies</span>
      </div>
      {impactQuery.isError && (
        <DataState
          kind="error"
          title="Could not load impact counts"
          detail={impactQuery.error.message}
          onRetry={() => void impactQuery.refetch()}
        />
      )}
      {deps.isLoading ? (
        <DataState kind="loading" />
      ) : deps.isError ? (
        <DataState
          kind="error"
          title="Could not load dependencies"
          detail={deps.error.message}
          onRetry={() => void deps.refetch()}
        />
      ) : !items.length ? (
        <DataState
          kind="empty"
          title="No dependencies found"
          detail="Try a different filter or add a dependency."
        />
      ) : (
        <div className="overflow-x-auto rounded-xl border bg-card">
          <table className="w-full min-w-[44rem] text-left text-sm">
            <thead className="border-b text-xs text-muted-foreground">
              <tr>
                {['Dependency', 'Project', 'Source', 'Section key', 'Open impacts', 'Actions'].map(
                  (label) => (
                    <th key={label} scope="col" className="px-4 py-3">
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
                    <td className="px-4 py-3">{projectName ?? '—'}</td>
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
                    <td className="px-4 py-3 font-mono">{impactQuery.isSuccess ? count : '—'}</td>
                    <td className="px-4 py-3 whitespace-nowrap">
                      {canEdit && item.dependencyId && (
                        <>
                          <Button variant="ghost" size="sm" onClick={() => setEditing(item)}>
                            Edit
                          </Button>
                          <Button
                            variant="ghost"
                            size="sm"
                            onClick={() => {
                              deletion.reset();
                              setDeleting(item);
                            }}
                          >
                            Delete
                          </Button>
                        </>
                      )}
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      )}
      {editing && (
        <DependencyEditor
          projectId={projectId}
          watches={watches.data ?? []}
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
