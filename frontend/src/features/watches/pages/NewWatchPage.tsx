import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { ArrowLeft, ArrowRight, Check, Globe, Plus, X } from 'lucide-react';
import { useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router';

import { features } from '@/app/features';
import { CopyButton } from '@/components/shared/data/CopyButton';
import { DataState } from '@/components/shared/data/DataState';
import { RelativeTime } from '@/components/shared/data/RelativeTime';
import { Badge } from '@/components/ui/display/badge';
import { Button } from '@/components/ui/form/button';
import { Input } from '@/components/ui/form/input';
import { useMe } from '@/features/auth/api';
import { organizationProjects, projectsKeys, projectSummary } from '@/features/projects/api';
import { ApiError } from '@/lib/api/api-error';
import { api } from '@/lib/api/client';
import { hasRole } from '@/lib/roles';
import { cn } from '@/lib/utils';
import { usePreferencesStore } from '@/stores/preferences-store';

const steps = ['Source', 'Sections', 'Schedule'];
const warningCopy = {
  LIKELY_JS_RENDERED: 'This page needs JavaScript.',
  ROBOTS_DISALLOWED: 'Robots.txt blocks this page.',
  LARGE_PAGE: 'This page is large.',
};

export function NewWatchPage() {
  const { data: me } = useMe();
  const activeOrg = usePreferencesStore((state) => state.activeOrganizationId);
  const activeProject = usePreferencesStore((state) => state.activeProjectId);
  const [search] = useSearchParams();
  const navigate = useNavigate();
  const client = useQueryClient();
  const orgId =
    me?.organizations?.find((item) => item.id === activeOrg)?.id ??
    me?.organizations?.[0]?.id ??
    '';
  const projects = useQuery(organizationProjects(orgId));
  const candidates = projects.data?.filter((project) => !project.archivedAt && project.id) ?? [];
  const [selection, setSelection] = useState(search.get('project') ?? activeProject ?? '');
  const project = candidates.find((item) => item.id === selection) ?? candidates[0];
  const projectId = project?.id ?? '';
  const summary = useQuery(projectSummary(projectId));
  const [step, setStep] = useState(0);
  const [url, setUrl] = useState('');
  const [name, setName] = useState('');
  const [mode, setMode] = useState<'WHOLE_PAGE' | 'SECTIONS'>('WHOLE_PAGE');
  const [sections, setSections] = useState<string[]>([]);
  const [intervalHours, setInterval] = useState(24);
  const [notify, setNotify] = useState(true);
  const preview = useMutation({
    mutationFn: async () =>
      (
        await api.POST('/api/v1/projects/{projectId}/watches/preview', {
          params: { path: { projectId } },
          body: { url: url.trim() },
        })
      ).data ?? null,
    onSuccess: (data) => {
      setName(data?.title?.slice(0, 200) ?? '');
      setSections([]);
    },
  });
  const create = useMutation({
    mutationFn: async () => {
      const { data } = await api.POST('/api/v1/projects/{projectId}/watches', {
        params: { path: { projectId } },
        body: {
          url: preview.data?.canonicalUrl ?? url.trim(),
          name: name.trim() || undefined,
          mode,
          sectionKeys: mode === 'SECTIONS' ? sections : [],
          intervalHours,
          notifyOnChange: notify,
        },
      });
      if (!data?.watchId) throw new Error('The watch response did not include an ID.');
      return data;
    },
    onSuccess: () => client.invalidateQueries({ queryKey: projectsKeys.all }),
  });
  const result = create.data;
  const data = preview.data;
  const found =
    data?.sections?.flatMap((section) => (section.key ? [{ ...section, key: section.key }] : [])) ??
    [];
  const back = () => void navigate(projectId ? `/app/projects/${projectId}` : '/app/projects');
  const blocked = data?.warnings?.includes('ROBOTS_DISALLOWED');

  if (!hasRole(me?.roles, 'MAINTAINER')) return <DataState kind="forbidden" role="MAINTAINER" />;
  return (
    <div className="flex h-full w-full flex-1 justify-end bg-background/70">
      <form
        className="flex w-full max-w-[660px] flex-col border-l bg-card"
        onSubmit={(event) => {
          event.preventDefault();
          if (step === 0) {
            if (data && !blocked) setStep(1);
            else if (!blocked && projectId && url.trim()) preview.mutate();
          } else if (step === 1 && (mode === 'WHOLE_PAGE' || sections.length)) setStep(2);
          else if (step === 2 && !result) create.mutate();
        }}
      >
        <header className="flex items-start justify-between gap-4 border-b px-5 py-4">
          <div>
            <h1 className="font-semibold">New watch</h1>
            <p className="mt-1 text-sm text-muted-foreground">
              {project?.name}
              {summary.data?.watchCount != null &&
                ` · ${summary.data.watchCount} of 20 watches used`}
            </p>
          </div>
          <Button
            type="button"
            variant="ghost"
            size="icon"
            aria-label="Close new watch"
            onClick={back}
            disabled={create.isPending}
          >
            <X aria-hidden />
          </Button>
        </header>
        <div className="flex-1 space-y-5 p-5">
          <ol aria-label="Watch setup steps" className="flex items-center gap-3 text-xs">
            {steps.map((label, index) => (
              <li
                key={label}
                aria-current={!result && index === step ? 'step' : undefined}
                className={cn('flex items-center gap-2', index > step && 'text-muted-foreground')}
              >
                <span
                  className={cn(
                    'grid size-6 place-items-center rounded-full border font-mono',
                    index === step && !result && 'border-primary text-primary',
                    (index < step || result) && 'text-emerald',
                  )}
                >
                  {index < step || result ? <Check className="size-3" aria-hidden /> : index + 1}
                </span>
                {label}
              </li>
            ))}
          </ol>
          {result ? (
            <section role="status" className="space-y-3 rounded-lg border p-4">
              <h2
                className={
                  result.baselineStatus === 'FAILED'
                    ? 'font-semibold text-rose'
                    : 'font-semibold text-emerald'
                }
              >
                {result.baselineStatus === 'FAILED' ? 'Baseline failed' : 'Baseline ready'}
              </h2>
              <p className="text-sm">{name || data?.canonicalUrl || url}</p>
              <p className="text-sm text-muted-foreground">
                {found.length} sections · Next check <RelativeTime at={result.nextCheckAt} />
              </p>
            </section>
          ) : step === 0 ? (
            <>
              {candidates.length > 1 && (
                <label className="grid gap-2 text-sm">
                  Project
                  <select
                    value={projectId}
                    className="h-9 rounded-md border border-input bg-background px-3"
                    onChange={(event) => {
                      setSelection(event.target.value);
                      preview.reset();
                    }}
                  >
                    {candidates.map((item) => (
                      <option key={item.id} value={item.id}>
                        {item.name}
                      </option>
                    ))}
                  </select>
                </label>
              )}
              {projects.isSuccess && !projectId && (
                <DataState
                  kind="empty"
                  title="No active projects"
                  detail="Create a project before adding a watch."
                  action={
                    <Button asChild variant="secondary">
                      <Link to="/app/projects">Go to projects</Link>
                    </Button>
                  }
                />
              )}
              <label className="grid gap-2 text-sm">
                Page or feed URL
                <div className="relative">
                  <Globe aria-hidden className="absolute top-2.5 left-3 size-4 text-subtle" />
                  <Input
                    required
                    type="url"
                    value={url}
                    maxLength={2048}
                    className="pl-9 font-mono"
                    onChange={(event) => {
                      setUrl(event.target.value);
                      preview.reset();
                      setName('');
                    }}
                  />
                </div>
                <span className="text-xs text-muted-foreground">
                  HTML pages and RSS feeds. Fetched once for the preview; nothing is saved yet.
                </span>
              </label>
              {preview.isPending && <DataState kind="loading" />}
              {preview.isError &&
                (preview.error instanceof ApiError &&
                preview.error.error === 'SOURCE_FETCH_BLOCKED' ? (
                  <DataState kind="blocked" detail={preview.error.message} />
                ) : (
                  <DataState
                    kind="error"
                    title="Couldn't load preview"
                    detail={preview.error.message}
                    requestId={
                      preview.error instanceof ApiError ? preview.error.requestId : undefined
                    }
                    onRetry={() => preview.mutate()}
                  />
                ))}
              {data && (
                <section className="rounded-xl border bg-background">
                  <header className="flex items-center gap-2 border-b p-3">
                    <h2 className="text-sm font-semibold">Preview</h2>
                    {data.kind && <Badge variant="tag">{data.kind}</Badge>}
                  </header>
                  <dl className="grid grid-cols-[auto_minmax(0,1fr)] items-center gap-x-4 gap-y-2 p-3 text-sm">
                    <dt className="text-muted-foreground">Title</dt>
                    <dd>{data.title || '—'}</dd>
                    <dt className="text-muted-foreground">Canonical URL</dt>
                    <dd className="flex min-w-0 items-center gap-1 font-mono text-xs">
                      <span className="truncate">{data.canonicalUrl}</span>
                      {data.canonicalUrl && (
                        <CopyButton value={data.canonicalUrl} label="Copy canonical URL" />
                      )}
                    </dd>
                    <dt className="text-muted-foreground">Warnings</dt>
                    <dd className={data.warnings?.length ? 'text-amber' : 'text-emerald'}>
                      {data.warnings?.length
                        ? data.warnings.map((warning) => warningCopy[warning]).join(' ')
                        : 'None. robots.txt allows SourceRippleBot.'}
                    </dd>
                  </dl>
                  <div className="divide-y border-t px-3 text-xs">
                    <div className="py-2 text-muted-foreground">{found.length} sections found</div>
                    {found.map((section) => (
                      <div key={section.key} className="flex flex-wrap gap-2 py-2">
                        <span className="font-mono text-muted-foreground">{section.key}</span>
                        <span>{section.title}</span>
                      </div>
                    ))}
                  </div>
                </section>
              )}
              <label className="grid gap-2 text-sm">
                Name
                <Input
                  value={name}
                  maxLength={200}
                  onChange={(event) => setName(event.target.value)}
                />
                <span className="text-xs text-muted-foreground">
                  Taken from the page title. Shown in lists.
                </span>
              </label>
            </>
          ) : step === 1 ? (
            <>
              <fieldset className="grid gap-2">
                <legend className="mb-2 text-sm font-semibold">What should we watch?</legend>
                {(
                  [
                    [
                      'WHOLE_PAGE',
                      'Whole page',
                      'Any changed section. Nav, header and footer are ignored.',
                    ],
                    ['SECTIONS', 'Selected sections', 'Only the sections ticked below.'],
                  ] as const
                ).map(([value, title, hint]) => (
                  <label
                    key={value}
                    className="flex items-start gap-3 rounded-lg border bg-background p-3"
                  >
                    <input
                      type="radio"
                      name="mode"
                      className="mt-1 accent-primary"
                      checked={mode === value}
                      onChange={() => setMode(value)}
                    />
                    <span className="text-sm">
                      <strong>{title}</strong>
                      <span className="block text-xs text-muted-foreground">{hint}</span>
                    </span>
                  </label>
                ))}
              </fieldset>
              {mode === 'SECTIONS' && (
                <section className="divide-y rounded-xl border bg-background">
                  <header className="flex items-center justify-between gap-2 p-3">
                    <h2 className="text-sm font-semibold">Sections</h2>
                    <Button
                      type="button"
                      size="sm"
                      variant="ghost"
                      onClick={() =>
                        setSections(
                          sections.length === found.length ? [] : found.map((item) => item.key),
                        )
                      }
                    >
                      {sections.length === found.length ? 'Clear all' : 'Select all'}
                    </Button>
                  </header>
                  {found.map((item) => (
                    <label key={item.key} className="flex items-start gap-3 p-3">
                      <input
                        type="checkbox"
                        className="mt-1 accent-primary"
                        checked={sections.includes(item.key)}
                        onChange={() =>
                          setSections((current) =>
                            current.includes(item.key)
                              ? current.filter((key) => key !== item.key)
                              : [...current, item.key],
                          )
                        }
                      />
                      <span className="min-w-0 text-sm">
                        {item.title}
                        <span className="block font-mono text-xs break-all text-muted-foreground">
                          {item.key}
                        </span>
                        {item.excerpt && (
                          <span className="block text-xs text-muted-foreground">
                            {item.excerpt}
                          </span>
                        )}
                      </span>
                    </label>
                  ))}
                </section>
              )}
            </>
          ) : (
            <>
              <label className="grid gap-2 text-sm">
                Check interval
                <select
                  value={intervalHours}
                  onChange={(event) => setInterval(Number(event.target.value))}
                  className="h-9 rounded-md border border-input bg-background px-3"
                >
                  {[1, 6, 12, 24, 48, 168].map((hours) => (
                    <option key={hours} value={hours}>
                      Every {hours} {hours === 1 ? 'hour' : 'hours'}
                    </option>
                  ))}
                </select>
                <span className="text-xs text-muted-foreground">
                  Each run is offset by up to ±10%.
                </span>
              </label>
              {features.inAppNotifications && (
                <label className="flex items-start gap-3 rounded-lg border bg-background p-3">
                  <input
                    type="checkbox"
                    role="switch"
                    className="mt-1 accent-primary"
                    checked={notify}
                    onChange={(event) => setNotify(event.target.checked)}
                  />
                  <span className="text-sm">
                    <strong>Notify on change</strong>
                    <span className="block text-xs text-muted-foreground">
                      In-app notification to project members when a selected section changes.
                    </span>
                  </span>
                </label>
              )}
              <section className="rounded-lg border p-3 text-sm">
                <h2 className="font-semibold">Summary</h2>
                <p className="mt-2 font-mono text-xs break-all text-muted-foreground">
                  {data?.canonicalUrl ?? url}
                </p>
                <Badge variant="tag" className="mt-2">
                  {mode === 'SECTIONS' ? `Sections · ${sections.length}` : 'Whole page'}
                </Badge>
              </section>
              {create.error && (
                <p role="alert" className="text-sm text-rose">
                  {create.error.message}
                </p>
              )}
            </>
          )}
        </div>
        <footer className="flex flex-wrap items-center gap-2 border-t p-5">
          <Button
            type="button"
            variant="ghost"
            disabled={create.isPending}
            onClick={() => (result || step === 0 ? back() : setStep(step - 1))}
          >
            {!result && step > 0 && <ArrowLeft aria-hidden />}
            {result ? 'Close' : step === 0 ? 'Cancel' : 'Back'}
          </Button>
          <div className="ml-auto flex flex-wrap gap-2">
            {result ? (
              <>
                <Button asChild variant="secondary">
                  <Link
                    to={`/app/dependencies?project=${projectId}&create=1&watch=${result.watchId}`}
                  >
                    <Plus aria-hidden />
                    Add dependency
                  </Link>
                </Button>
                <Button asChild>
                  <Link to={`/app/watches/${result.watchId}`}>
                    Open watch
                    <ArrowRight aria-hidden />
                  </Link>
                </Button>
              </>
            ) : (
              <Button
                type="submit"
                disabled={
                  !projectId ||
                  preview.isPending ||
                  create.isPending ||
                  (step === 0 && (!url.trim() || blocked)) ||
                  (step === 1 && mode === 'SECTIONS' && !sections.length)
                }
              >
                {step === 0 && !data
                  ? preview.isPending
                    ? 'Checking…'
                    : 'Preview'
                  : step === 2
                    ? create.isPending
                      ? 'Creating watch…'
                      : 'Create watch'
                    : 'Continue'}
                <ArrowRight aria-hidden />
              </Button>
            )}
          </div>
        </footer>
      </form>
    </div>
  );
}
