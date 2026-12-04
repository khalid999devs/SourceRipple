import { useMutation, useQueryClient } from '@tanstack/react-query';
import { ArrowRight, Check, CircleCheck, Copy, LogOut, RefreshCw } from 'lucide-react';
import { useState, type FormEvent } from 'react';
import { Navigate, useNavigate, useSearchParams } from 'react-router';
import { toast } from 'sonner';

import { features } from '@/app/features';
import { UserMenu } from '@/components/layout/sidebar/UserMenu';
import { BrandIcon } from '@/components/shared/BrandIcon';
import { Button } from '@/components/ui/form/button';
import { Input } from '@/components/ui/form/input';
import { authKeys, useLogout, useMe } from '@/features/auth/api';
import { api } from '@/lib/api/client';
import { notifyError } from '@/lib/notify';
import { hasRole } from '@/lib/roles';
import { cn } from '@/lib/utils';
import { usePreferencesStore } from '@/stores/preferences-store';

import { AutoWorkspace } from '../components/AutoWorkspace';

const steps = ['Organization', 'Project', 'First watch'];
const titles = ['Create an organization', 'Create a project', 'Add your first watch'];
const descriptions = [
  'Shown to members you invite.',
  'A project groups the pages one codebase or team depends on.',
  'Your first check runs when you create the watch.',
];

function slug(value: string) {
  return value
    .normalize('NFKD')
    .replace(/\p{M}/gu, '')
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, '-')
    .replace(/^-|-$/g, '');
}

export function OnboardingPage() {
  const me = useMe();
  const logout = useLogout();
  const client = useQueryClient();
  const navigate = useNavigate();
  const [search, setSearch] = useSearchParams();
  const [name, setName] = useState('');
  const [projectName, setProjectName] = useState('');
  const [description, setDescription] = useState('');
  const [url, setUrl] = useState('');
  const setOrganization = usePreferencesStore((state) => state.setActiveOrganization);
  const setProject = usePreferencesStore((state) => state.setActiveProject);
  const organization = me.data?.organizations?.find(
    (item) => item.owner && item.id === search.get('organization'),
  );
  const organizationId = organization?.id;
  const projectId = search.get('project');
  const step = !organizationId || search.has('edit') ? 0 : projectId ? 2 : 1;
  const maintainer = hasRole(me.data?.roles, 'MAINTAINER');
  const user = me.data?.user;

  const save = useMutation({
    async mutationFn() {
      if (step === 0) {
        const body = { name: name.trim() };
        const response = organizationId
          ? await api.PATCH('/api/v1/organizations/{organizationId}', {
              params: { path: { organizationId } },
              body,
            })
          : await api.POST('/api/v1/organizations', { body });
        const id = response.data?.id;
        if (!id) throw new Error('The organization response did not include an ID.');
        await client.invalidateQueries({ queryKey: authKeys.me() });
        setOrganization(id);
        setSearch({ organization: id });
      } else if (step === 1 && organizationId) {
        const { data } = await api.POST('/api/v1/organizations/{organizationId}/projects', {
          params: { path: { organizationId } },
          body: { name: projectName.trim(), description: description.trim() || undefined },
        });
        if (!data?.id) throw new Error('The project response did not include an ID.');
        setProject(data.id);
        setSearch({ organization: organizationId, project: data.id });
      } else if (projectId) {
        const { data } = await api.POST('/api/v1/projects/{projectId}/watches', {
          params: { path: { projectId } },
          body: { url: url.trim(), mode: 'WHOLE_PAGE', notifyOnChange: true },
        });
        if (!data?.watchId) throw new Error('The watch response did not include an ID.');
        if (data.baselineStatus === 'FAILED') toast.error('The baseline check failed');
        else toast.success('Baseline ready');
        await navigate(`/app/watches/${data.watchId}`);
      }
    },
    onError: notifyError,
  });

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    save.mutate();
  }

  function editOrganization() {
    if (!organizationId) return;
    setName(organization?.name ?? '');
    setSearch({ organization: organizationId, edit: 'organization' });
  }

  async function copyEmail() {
    if (!user?.email) return;
    try {
      await navigator.clipboard.writeText(user.email);
      toast.success('Copied');
    } catch (error) {
      notifyError(error);
    }
  }

  if (!features.multipleOrganizations && maintainer) {
    if (me.data?.organizations?.length) return <Navigate to="/app" replace />;
    return <AutoWorkspace displayName={user?.displayName} />;
  }

  return (
    <div className="min-h-dvh w-full">
      <header className="flex h-14 items-center gap-3 border-b px-4 sm:px-6">
        <BrandIcon size={18} />
        <strong className="text-sm font-semibold">SourceRipple</strong>
        <div className="ml-auto max-w-52 min-w-32 overflow-hidden rounded-lg border">
          <UserMenu collapsed={false} />
        </div>
      </header>
      <main
        className={cn(
          'mx-auto w-full px-4',
          maintainer
            ? 'max-w-[552px] pt-12 pb-10 sm:pt-[89px]'
            : 'grid min-h-[calc(100dvh-3.5rem)] max-w-[512px] place-items-center py-8',
        )}
      >
        {maintainer ? (
          <>
            <div className="text-center">
              <h1 className="text-[22px] font-semibold">Set up your workspace</h1>
              <p className="mt-2 text-sm text-muted-foreground">
                Three steps. Your first check runs when you create the watch.
              </p>
            </div>
            <ol
              aria-label="Setup steps"
              className="my-7 flex items-center justify-center gap-2.5 text-[13px]"
            >
              {steps.map((label, index) => (
                <li
                  key={label}
                  aria-current={index === step ? 'step' : undefined}
                  className={cn(
                    'flex items-center gap-2 whitespace-nowrap',
                    index !== step && 'text-muted-foreground',
                  )}
                >
                  <span
                    className={cn(
                      'grid size-5 shrink-0 place-items-center rounded-full border font-mono text-[11px]',
                      index === step && 'border-primary bg-primary-solid text-primary-foreground',
                      index < step && 'border-primary/40 bg-primary/10 text-primary',
                    )}
                  >
                    {index < step ? <Check className="size-3" aria-hidden /> : index + 1}
                  </span>
                  {label}
                  {index < steps.length - 1 && (
                    <span className="ml-0.5 hidden h-px w-14 bg-border sm:block" aria-hidden />
                  )}
                </li>
              ))}
            </ol>
            <form onSubmit={submit} className="rounded-xl border bg-card">
              <div className="px-6 pt-5">
                <h2 className="text-base font-semibold">{titles[step]}</h2>
                <p className="mt-1 text-[13px] text-muted-foreground">{descriptions[step]}</p>
              </div>
              <div className="grid gap-4 p-6 text-[13px]">
                {step === 0 && (
                  <label htmlFor="onboarding-org" className="grid gap-2">
                    Organization name
                    <Input
                      id="onboarding-org"
                      required
                      maxLength={100}
                      value={name}
                      onChange={(event) => setName(event.target.value)}
                    />
                  </label>
                )}
                {step === 1 && (
                  <>
                    <div className="flex items-center gap-2 border-b pb-3">
                      <CircleCheck className="size-4 text-emerald" aria-hidden />
                      <span>
                        Organization <strong>{organization?.name}</strong> created
                      </span>
                      <Button
                        type="button"
                        size="sm"
                        variant="ghost"
                        className="ml-auto"
                        onClick={editOrganization}
                      >
                        Edit
                      </Button>
                    </div>
                    <label htmlFor="onboarding-project" className="grid gap-2">
                      Project name
                      <Input
                        id="onboarding-project"
                        required
                        maxLength={100}
                        value={projectName}
                        onChange={(event) => setProjectName(event.target.value)}
                      />
                    </label>
                    <label htmlFor="onboarding-slug" className="grid gap-2">
                      Slug
                      <Input
                        id="onboarding-slug"
                        readOnly
                        value={`${slug(organization?.name ?? '')} / ${slug(projectName)}`}
                        className="font-mono"
                      />
                      <span className="text-xs text-muted-foreground">
                        Unique within {organization?.name}. Used in URLs and the API.
                      </span>
                    </label>
                    <label htmlFor="onboarding-description" className="grid gap-2">
                      Description (optional)
                      <textarea
                        id="onboarding-description"
                        value={description}
                        maxLength={1000}
                        onChange={(event) => setDescription(event.target.value)}
                        className="min-h-16 rounded-md border border-input bg-card p-3"
                      />
                    </label>
                  </>
                )}
                {step === 2 && (
                  <label htmlFor="onboarding-url" className="grid gap-2">
                    URL to watch
                    <Input
                      id="onboarding-url"
                      type="url"
                      required
                      maxLength={2048}
                      value={url}
                      onChange={(event) => setUrl(event.target.value)}
                    />
                  </label>
                )}
              </div>
              <footer className="flex justify-end gap-2 border-t px-6 py-3.5">
                {step === 1 && (
                  <Button type="button" size="sm" variant="ghost" onClick={editOrganization}>
                    Back
                  </Button>
                )}
                {step === 2 && (
                  <Button
                    type="button"
                    variant="ghost"
                    onClick={() => void navigate(`/app/projects/${projectId}`)}
                  >
                    Back
                  </Button>
                )}
                <Button type="submit" size="sm" disabled={save.isPending}>
                  {save.isPending
                    ? 'Saving…'
                    : step === 0
                      ? organizationId
                        ? 'Save organization'
                        : 'Create organization'
                      : step === 1
                        ? 'Create project'
                        : 'Create watch'}
                  <ArrowRight aria-hidden />
                </Button>
              </footer>
            </form>
          </>
        ) : (
          <section className="w-full rounded-xl border bg-card p-6 sm:p-8">
            <h1 className="text-center text-[22px] font-semibold">Ask the owner to add you</h1>
            <p className="mx-auto mt-2 max-w-[360px] text-center text-[13px] leading-5 text-muted-foreground">
              You're not in an organization yet. Send this email to the organization owner; they add
              you in Settings › Members.
            </p>
            <p className="mt-6 text-xs text-muted-foreground">Your email</p>
            <div className="mt-2 flex items-center justify-between gap-3 rounded-md border py-1 pr-1 pl-3">
              <span className="truncate font-mono text-[13px]">{user?.email}</span>
              <Button variant="secondary" size="sm" onClick={() => void copyEmail()}>
                <Copy aria-hidden />
                Copy
              </Button>
            </div>
            <footer className="mt-6 flex flex-wrap items-center justify-between gap-2">
              <span className="text-xs text-muted-foreground">
                Signed in as {user?.displayName}
              </span>
              <div className="flex gap-2">
                <Button variant="ghost" size="sm" onClick={() => logout.mutate()}>
                  <LogOut aria-hidden />
                  Sign out
                </Button>
                <Button
                  variant="secondary"
                  size="sm"
                  disabled={me.isFetching}
                  onClick={() =>
                    void me.refetch().then(({ data }) => {
                      if (data?.organizations?.length) void navigate('/app');
                    })
                  }
                >
                  <RefreshCw aria-hidden />
                  Check again
                </Button>
              </div>
            </footer>
          </section>
        )}
      </main>
    </div>
  );
}
