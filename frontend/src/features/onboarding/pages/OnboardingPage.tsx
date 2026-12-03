import { useMutation, useQueryClient } from '@tanstack/react-query';
import { ArrowRight, Check, CircleCheck, Copy, LogOut, RefreshCw } from 'lucide-react';
import { useState, type FormEvent } from 'react';
import { useNavigate, useSearchParams } from 'react-router';
import { toast } from 'sonner';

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

  return (
    <div className="min-h-dvh w-full">
      <header className="flex h-16 items-center gap-2 border-b px-4 sm:px-8">
        <BrandIcon />
        <strong>SourceRipple</strong>
        <div className="ml-auto w-40">
          <UserMenu collapsed={false} />
        </div>
      </header>
      <main className="mx-auto w-full max-w-[568px] px-4 pt-12 sm:pt-[68px]">
        {maintainer ? (
          <>
            <div className="text-center">
              <h1 className="text-[24px] font-semibold">Set up your workspace</h1>
              <p className="mt-1 text-sm text-muted-foreground">
                Three steps. Your first check runs when you create the watch.
              </p>
            </div>
            <ol
              aria-label="Setup steps"
              className="my-6 flex items-center justify-center gap-3 text-xs"
            >
              {steps.map((label, index) => (
                <li
                  key={label}
                  aria-current={index === step ? 'step' : undefined}
                  className={cn('flex items-center gap-2', index > step && 'text-muted-foreground')}
                >
                  <span
                    className={cn(
                      'grid size-6 place-items-center rounded-full border font-mono',
                      index === step && 'border-primary text-primary',
                      index < step && 'text-emerald',
                    )}
                  >
                    {index < step ? <Check className="size-3" aria-hidden /> : index + 1}
                  </span>
                  {label}
                </li>
              ))}
            </ol>
            <form onSubmit={submit} className="rounded-xl border bg-card">
              <div className="border-b px-5 py-4">
                <h2 className="text-base font-semibold">{titles[step]}</h2>
                <p className="mt-1 text-sm text-muted-foreground">{descriptions[step]}</p>
              </div>
              <div className="grid gap-4 p-5 text-sm">
                {step === 0 && (
                  <label className="grid gap-2">
                    Organization name
                    <Input
                      required
                      maxLength={100}
                      value={name}
                      onChange={(event) => setName(event.target.value)}
                    />
                  </label>
                )}
                {step === 1 && (
                  <>
                    <div className="flex items-center gap-2 rounded-md border bg-surface-2 px-3 py-1.5">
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
                    <label className="grid gap-2">
                      Project name
                      <Input
                        required
                        maxLength={100}
                        value={projectName}
                        onChange={(event) => setProjectName(event.target.value)}
                      />
                    </label>
                    <label className="grid gap-2">
                      Slug
                      <Input
                        readOnly
                        value={`${slug(organization?.name ?? '')} / ${slug(projectName)}`}
                        className="font-mono"
                      />
                      <span className="text-xs text-muted-foreground">
                        Unique within {organization?.name}. Used in URLs and the API.
                      </span>
                    </label>
                    <label className="grid gap-2">
                      Description (optional)
                      <textarea
                        value={description}
                        maxLength={1000}
                        onChange={(event) => setDescription(event.target.value)}
                        className="min-h-[72px] rounded-md border bg-background p-3"
                      />
                    </label>
                  </>
                )}
                {step === 2 && (
                  <label className="grid gap-2">
                    URL to watch
                    <Input
                      type="url"
                      required
                      maxLength={2048}
                      value={url}
                      onChange={(event) => setUrl(event.target.value)}
                    />
                  </label>
                )}
              </div>
              <footer className="flex justify-end gap-2 border-t px-5 py-4">
                {step === 1 && (
                  <Button type="button" variant="ghost" onClick={editOrganization}>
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
                <Button type="submit" disabled={save.isPending}>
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
          <section className="rounded-xl border bg-card p-6">
            <h1 className="text-[22px] font-semibold">Ask the owner to add you</h1>
            <p className="mt-2 text-sm text-muted-foreground">
              You're not in an organization yet. Send this email to the organization owner; they add
              you in Settings › Members.
            </p>
            <p className="mt-5 text-xs text-muted-foreground">Your email</p>
            <div className="mt-2 flex items-center justify-between gap-3 rounded-md border px-3 py-1">
              <span className="truncate font-mono text-sm">{user?.email}</span>
              <Button variant="secondary" size="sm" onClick={() => void copyEmail()}>
                <Copy aria-hidden />
                Copy
              </Button>
            </div>
            <footer className="mt-5 flex flex-wrap items-center justify-between gap-2">
              <span className="text-xs text-muted-foreground">
                Signed in as {user?.displayName}
              </span>
              <div className="flex gap-2">
                <Button variant="ghost" onClick={() => logout.mutate()}>
                  <LogOut aria-hidden />
                  Sign out
                </Button>
                <Button
                  variant="secondary"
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
