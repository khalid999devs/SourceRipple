import { useQuery } from '@tanstack/react-query';
import type { ColumnDef } from '@tanstack/react-table';
import { Plus, Search } from 'lucide-react';
import { useState } from 'react';
import { Link, useParams } from 'react-router';

import { DataState } from '@/components/shared/data/DataState';
import { DataTable } from '@/components/shared/data/DataTable';
import { RelativeTime } from '@/components/shared/data/RelativeTime';
import { StatusBadge } from '@/components/shared/data/StatusBadge';
import { Badge } from '@/components/ui/display/badge';
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/display/tabs';
import { Button } from '@/components/ui/form/button';
import { Input } from '@/components/ui/form/input';
import { useMe } from '@/features/auth/api';
import { projectDetail, projectSummary, projectWatches } from '@/features/projects/api';
import { ProjectEditor } from '@/features/projects/components/ProjectEditor';
import { api } from '@/lib/api/client';
import type { components } from '@/lib/api/schema';
import { hasRole } from '@/lib/roles';

type Watch = components['schemas']['WatchResponse'];

const columns: ColumnDef<Watch>[] = [
  {
    id: 'source',
    header: 'Source',
    cell: ({ row }) => (
      <Link to={`/app/watches/${row.original.watchId}`} className="block py-1.5 hover:text-primary">
        <span className="block font-medium">{row.original.name ?? row.original.canonicalUrl}</span>
        <span className="font-mono text-xs text-muted-foreground">{row.original.canonicalUrl}</span>
      </Link>
    ),
  },
  {
    id: 'mode',
    header: 'Mode',
    cell: ({ row }) => (
      <Badge variant="tag">
        {row.original.mode === 'SECTIONS'
          ? `Sections · ${row.original.sectionKeys?.length ?? 0}`
          : 'Whole page'}
      </Badge>
    ),
  },
  {
    id: 'status',
    header: 'Status',
    cell: ({ row }) => (row.original.status ? <StatusBadge status={row.original.status} /> : '—'),
  },
  {
    id: 'last',
    header: 'Last check',
    cell: ({ row }) => <RelativeTime at={row.original.lastCheckedAt} />,
  },
  {
    id: 'next',
    header: 'Next check',
    cell: ({ row }) => <RelativeTime at={row.original.nextCheckAt} />,
  },
];

export function ProjectDetailPage() {
  const { projectId = '' } = useParams();
  const { data: me } = useMe();
  const project = useQuery(projectDetail(projectId));
  const summary = useQuery(projectSummary(projectId));
  const watches = useQuery(projectWatches(projectId));
  const [search, setSearch] = useState('');
  const [status, setStatus] = useState('');
  const [mode, setMode] = useState('');
  const [tab, setTab] = useState('watches');
  const [editor, setEditor] = useState<'edit' | 'archive'>();
  const params = { path: { projectId }, query: { page: 0, size: 100 } };
  const dependencies = useQuery({
    queryKey: ['projects', projectId, 'dependencies'],
    enabled: tab === 'dependencies',
    queryFn: async () =>
      (await api.GET('/api/v1/projects/{projectId}/dependencies', { params })).data?.items ?? [],
  });
  const changes = useQuery({
    queryKey: ['projects', projectId, 'changes'],
    enabled: tab === 'changes',
    queryFn: async () =>
      (await api.GET('/api/v1/projects/{projectId}/changes', { params })).data?.items ?? [],
  });
  const impacts = useQuery({
    queryKey: ['projects', projectId, 'impacts'],
    enabled: tab === 'impacts',
    queryFn: async () =>
      (await api.GET('/api/v1/projects/{projectId}/impacts', { params })).data?.items ?? [],
  });

  if (project.isPending) return <DataState kind="loading" />;
  if (project.isError)
    return (
      <DataState
        kind="error"
        title="Couldn't load project"
        detail={project.error.message}
        onRetry={() => void project.refetch()}
      />
    );
  const canEdit = !project.data?.archivedAt && hasRole(me?.roles, 'MAINTAINER');
  const newImpacts = summary.data?.impactsByStatus?.NEW;
  const open = summary.data
    ? (newImpacts ?? 0) + (summary.data.impactsByStatus?.INVESTIGATING ?? 0)
    : null;
  const rows = (watches.data ?? []).filter(
    (watch) =>
      (!status || watch.status === status) &&
      (!mode || watch.mode === mode) &&
      [watch.name, watch.canonicalUrl].some((value) =>
        value?.toLowerCase().includes(search.trim().toLowerCase()),
      ),
  );

  const tabInfo = [
    ['watches', 'Watches'],
    ['dependencies', 'Dependencies'],
    ['changes', 'Changes'],
    ['impacts', 'Impacts'],
    ['settings', 'Settings'],
  ] as const;
  const list = tab === 'dependencies' ? dependencies : tab === 'changes' ? changes : impacts;

  return (
    <div className="mx-auto w-full max-w-[1440px] space-y-6 px-4 py-5 lg:px-8 lg:py-6">
      <header className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <div className="flex flex-wrap items-baseline gap-2">
            <h1 className="text-[22px] font-semibold">{project.data?.name}</h1>
            <span className="font-mono text-xs text-subtle">{project.data?.slug}</span>
          </div>
          {project.data?.description && (
            <p className="mt-1 text-sm text-muted-foreground">{project.data.description}</p>
          )}
        </div>
        {canEdit && (
          <Button asChild variant="secondary">
            <Link to={`/app/dependencies?project=${projectId}&create=1`}>
              <Plus aria-hidden />
              Add dependency
            </Link>
          </Button>
        )}
      </header>
      <section className="grid grid-cols-2 gap-px overflow-hidden rounded-xl border bg-border sm:grid-cols-4">
        {[
          ['Watches', summary.data?.watchCount ?? '—', '/ 20'],
          ['Open impacts', open ?? '—', newImpacts ? `${newImpacts} new` : ''],
          ['Failing sources', summary.data?.failingSources ?? '—', ''],
          ['Last check', <RelativeTime at={summary.data?.lastCheckAt} />, ''],
        ].map(([label, value, caption]) => (
          <div key={String(label)} className="bg-card px-4 py-3">
            <p className="text-xs text-muted-foreground">{label}</p>
            <div className="mt-1 font-mono text-xl">
              {value} <span className="text-xs text-muted-foreground">{caption}</span>
            </div>
          </div>
        ))}
      </section>
      <Tabs value={tab} onValueChange={setTab}>
        <TabsList
          aria-label="Project views"
          className="h-9 w-full justify-start gap-4 overflow-x-auto rounded-none border-0 border-b bg-transparent p-0"
        >
          {tabInfo.map(([value, title]) => (
            <TabsTrigger
              key={value}
              value={value}
              className="rounded-none border-b-2 border-transparent px-0 data-[state=active]:border-primary data-[state=active]:bg-transparent"
            >
              {title}
            </TabsTrigger>
          ))}
        </TabsList>
        <TabsContent value="watches" className="space-y-4">
          <div className="flex flex-wrap gap-2">
            <label className="relative">
              <Search
                className="absolute top-2.5 left-3 size-4 text-muted-foreground"
                aria-hidden
              />
              <Input
                aria-label="Filter watches"
                placeholder="Filter by name or URL"
                className="pl-9"
                value={search}
                onChange={(event) => setSearch(event.target.value)}
              />
            </label>
            <select
              value={status}
              aria-label="Status"
              onChange={(event) => setStatus(event.target.value)}
              className="rounded-full border border-input bg-surface-2 px-3 text-xs"
            >
              <option value="">Status</option>
              {['ACTIVE', 'PAUSED', 'PAUSED_BY_ADMIN', 'ERROR', 'UNSUPPORTED'].map((value) => (
                <option key={value}>{value}</option>
              ))}
            </select>
            <select
              value={mode}
              aria-label="Mode"
              onChange={(event) => setMode(event.target.value)}
              className="rounded-full border border-input bg-surface-2 px-3 text-xs"
            >
              <option value="">Mode</option>
              <option value="WHOLE_PAGE">Whole page</option>
              <option value="SECTIONS">Selected sections</option>
            </select>
            <span className="ml-auto self-center font-mono text-xs text-subtle">
              {watches.data?.length ?? '—'} of 20 watches
            </span>
          </div>
          {watches.isPending ? (
            <DataState kind="loading" />
          ) : watches.isError ? (
            <DataState
              kind="error"
              title="Couldn't load watches"
              detail={watches.error.message}
              onRetry={() => void watches.refetch()}
            />
          ) : (
            <DataTable
              rows={rows}
              columns={columns}
              rowId={(watch) => watch.watchId ?? ''}
              label="Project watches"
              page={0}
              size={20}
              totalItems={rows.length}
              onPageChange={() => {}}
              empty={
                <DataState
                  kind="empty"
                  title="No watches found"
                  detail="Watches for this project will appear here."
                  action={
                    canEdit && (
                      <Button asChild variant="secondary">
                        <Link to={`/app/watches/new?project=${projectId}`}>New watch</Link>
                      </Button>
                    )
                  }
                />
              }
            />
          )}
        </TabsContent>
        {['dependencies', 'changes', 'impacts'].map((name) => (
          <TabsContent key={name} value={name}>
            {list.isPending ? (
              <DataState kind="loading" />
            ) : list.isError ? (
              <DataState
                kind="error"
                title={`Couldn't load ${name}`}
                detail={list.error.message}
                onRetry={() => void list.refetch()}
              />
            ) : list.data?.length ? (
              <ul className="divide-y rounded-xl border bg-card">
                {tab === 'dependencies'
                  ? dependencies.data?.map((item) => (
                      <li key={item.dependencyId} className="p-4 text-sm">
                        {item.displayName}
                      </li>
                    ))
                  : tab === 'changes'
                    ? changes.data?.map((item) => (
                        <li
                          key={item.changeId}
                          className="flex items-center justify-between gap-2 p-4 text-sm"
                        >
                          <Link
                            className="truncate hover:text-primary"
                            to={`/app/changes/${item.changeId}`}
                          >
                            {item.canonicalUrl}
                          </Link>
                          <RelativeTime at={item.occurredAt} />
                        </li>
                      ))
                    : impacts.data?.map((item) => (
                        <li key={item.impactId} className="flex items-center gap-2 p-4 text-sm">
                          {item.reviewStatus && <StatusBadge status={item.reviewStatus} />}
                          <Link
                            to={`/app/impacts?selected=${item.impactId}`}
                            className="hover:text-primary"
                          >
                            {item.displayName}
                          </Link>
                        </li>
                      ))}
              </ul>
            ) : (
              <DataState
                kind="empty"
                title={`No ${name}`}
                detail={`Project ${name} will appear here.`}
              />
            )}
          </TabsContent>
        ))}
        <TabsContent value="settings">
          <section className="flex flex-wrap gap-2 rounded-xl border bg-card p-4">
            {canEdit ? (
              <>
                <Button variant="secondary" onClick={() => setEditor('edit')}>
                  Edit project
                </Button>
                <Button
                  variant="outline"
                  className="text-rose"
                  onClick={() => setEditor('archive')}
                >
                  Archive project
                </Button>
              </>
            ) : (
              <span className="text-sm text-muted-foreground">
                {project.data?.archivedAt ? 'Project archived' : 'Requires MAINTAINER'}
              </span>
            )}
          </section>
        </TabsContent>
      </Tabs>
      {editor && project.data && (
        <ProjectEditor
          mode={editor}
          organizationId={project.data.organizationId ?? ''}
          project={project.data}
          onClose={() => setEditor(undefined)}
        />
      )}
    </div>
  );
}
