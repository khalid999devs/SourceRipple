import { useMutation, useQueries, useQuery, useQueryClient } from '@tanstack/react-query';
import { Mail, UserMinus, UserPlus } from 'lucide-react';
import { useState, type FormEvent } from 'react';
import { Navigate } from 'react-router';

import { features } from '@/app/features';
import { DataState } from '@/components/shared/data/DataState';
import { RelativeTime } from '@/components/shared/data/RelativeTime';
import { ThemePicker } from '@/components/shared/ThemePicker';
import { Badge } from '@/components/ui/display/badge';
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/display/tabs';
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
import { authKeys, useMe } from '@/features/auth/api';
import { organizationProjects, projectWatches } from '@/features/projects/api';
import { api } from '@/lib/api/client';
import { notifyError } from '@/lib/notify';
import { usePreferencesStore } from '@/stores/preferences-store';

const tabClass =
  'rounded-none border-b-2 border-transparent px-0 data-[state=active]:border-primary data-[state=active]:bg-transparent';

function roleLabel(role: string) {
  return role.slice(0, 1) + role.slice(1).toLowerCase();
}

export function SettingsPage() {
  const { data: me } = useMe();
  const active = usePreferencesStore((state) => state.activeOrganizationId);
  const organization =
    me?.organizations?.find((item) => item.id === active) ?? me?.organizations?.[0];
  if (!organization?.id) return <Navigate to="/app/onboarding" replace />;

  return (
    <OrganizationSettings
      key={organization.id}
      organizationId={organization.id}
      name={organization.name ?? ''}
      owner={Boolean(organization.owner)}
    />
  );
}

function OrganizationSettings({
  organizationId,
  name,
  owner,
}: {
  organizationId: string;
  name: string;
  owner: boolean;
}) {
  const { data: me } = useMe();
  const client = useQueryClient();
  const [email, setEmail] = useState('');
  const [organizationName, setOrganizationName] = useState(name);
  const [page, setPage] = useState(0);
  const [confirmation, confirm] = useState<{ name: string; userId?: string } | null>(null);
  const setActiveOrganization = usePreferencesStore((state) => state.setActiveOrganization);
  const path = { organizationId };
  const key = ['settings', organizationId, 'members'] as const;
  const members = useQuery({
    queryKey: [...key, page],
    queryFn: async () =>
      (
        await api.GET('/api/v1/organizations/{organizationId}/members', {
          params: { path, query: { page, size: 20 } },
        })
      ).data ?? null,
  });
  const projects = useQuery(organizationProjects(organizationId));
  const watches = useQueries({
    queries: (projects.data ?? []).flatMap((project) =>
      project.id && !project.archivedAt ? [projectWatches(project.id)] : [],
    ),
  });
  const activeWatches =
    projects.isSuccess && watches.every((result) => result.isSuccess)
      ? watches.reduce(
          (count, result) =>
            count + (result.data?.filter((watch) => watch.status === 'ACTIVE').length ?? 0),
          0,
        )
      : undefined;
  const add = useMutation({
    mutationFn: () =>
      api.POST('/api/v1/organizations/{organizationId}/members', {
        params: { path },
        body: { email: email.trim() },
      }),
    async onSuccess() {
      setEmail('');
      await client.invalidateQueries({ queryKey: key });
    },
    onError: notifyError,
  });
  const rename = useMutation({
    mutationFn: () =>
      api.PATCH('/api/v1/organizations/{organizationId}', {
        params: { path },
        body: { name: organizationName.trim() },
      }),
    onSuccess: () => client.invalidateQueries({ queryKey: authKeys.me() }),
    onError: notifyError,
  });
  const remove = useMutation({
    mutationFn: async (target: { userId?: string }) => {
      if (target.userId) {
        await api.DELETE('/api/v1/organizations/{organizationId}/members/{userId}', {
          params: { path: { ...path, userId: target.userId } },
        });
      } else {
        await api.DELETE('/api/v1/organizations/{organizationId}', { params: { path } });
      }
    },
    async onSuccess(_, target) {
      confirm(null);
      if (!target.userId) setActiveOrganization(null);
      if (target.userId && page > 0 && members.data?.items?.length === 1) setPage(page - 1);
      await client.invalidateQueries({ queryKey: target.userId ? key : authKeys.me() });
    },
    onError: notifyError,
  });

  function addMember(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    add.mutate();
  }

  return (
    <div className="mx-auto w-full max-w-[1440px] px-4 py-5 lg:px-8 lg:py-6">
      <h1 className="text-[22px] font-semibold">Settings</h1>
      <p className="mt-1 text-sm text-muted-foreground">
        {name}
        {members.data?.totalItems != null && ` · ${members.data.totalItems} members`}
      </p>
      <Tabs defaultValue="members" className="mt-8 gap-6">
        <TabsList
          aria-label="Settings"
          className="h-9 w-full justify-start gap-5 rounded-none border-0 border-b bg-transparent p-0"
        >
          <TabsTrigger value="profile" className={tabClass}>
            Profile
          </TabsTrigger>
          <TabsTrigger value="organization" className={tabClass}>
            Organization
          </TabsTrigger>
          <TabsTrigger value="members" className={tabClass}>
            Members
          </TabsTrigger>
        </TabsList>
        <TabsContent value="profile">
          <section className="grid max-w-lg gap-4 rounded-xl border bg-card p-4">
            <h2 className="font-semibold">Profile</h2>
            <div className="text-sm">{me?.user?.displayName}</div>
            <div className="font-mono text-xs text-muted-foreground">{me?.user?.email}</div>
            <div className="flex flex-wrap gap-2">
              {me?.roles?.map((role) => (
                <Badge key={role} variant="tag">
                  {roleLabel(role)}
                </Badge>
              ))}
            </div>
          </section>
          <section className="mt-4 grid max-w-lg gap-3 rounded-xl border bg-card p-4">
            <div>
              <h2 className="font-semibold">Appearance</h2>
              <p className="mt-1 text-sm text-muted-foreground">
                Light, dark, or the same as your system. Saved in this browser.
              </p>
            </div>
            <ThemePicker />
          </section>
        </TabsContent>
        <TabsContent value="organization">
          <form
            className="grid max-w-lg gap-4 rounded-xl border bg-card p-4"
            onSubmit={(event) => {
              event.preventDefault();
              rename.mutate();
            }}
          >
            <h2 className="font-semibold">Organization</h2>
            <label className="grid gap-2 text-sm">
              Name
              <Input
                value={organizationName}
                required
                maxLength={100}
                readOnly={!owner}
                onChange={(event) => setOrganizationName(event.target.value)}
              />
            </label>
            {owner && (
              <div className="flex flex-wrap gap-2">
                <Button
                  type="submit"
                  disabled={
                    rename.isPending || !organizationName.trim() || organizationName === name
                  }
                >
                  Save changes
                </Button>
                {features.multipleOrganizations && (
                  <Button
                    type="button"
                    variant="outline"
                    className="text-rose"
                    onClick={() => confirm({ name })}
                  >
                    Delete organization
                  </Button>
                )}
              </div>
            )}
          </form>
        </TabsContent>
        <TabsContent value="members" className="grid gap-6 lg:grid-cols-[minmax(0,1fr)_320px]">
          <div className="min-w-0 space-y-4">
            {owner && (
              <form onSubmit={addMember} className="rounded-xl border bg-card">
                <h2 className="border-b px-4 py-3.5 text-sm font-semibold">Add a member</h2>
                <div className="grid gap-2 p-4">
                  <label htmlFor="add-email" className="text-xs text-muted-foreground">
                    Email of an existing SourceRipple account
                  </label>
                  <div className="flex flex-wrap gap-2 sm:flex-nowrap">
                    <div className="relative min-w-0 flex-1">
                      <Mail
                        aria-hidden
                        className="absolute top-2.5 left-3 size-4 text-muted-foreground"
                      />
                      <Input
                        id="add-email"
                        type="email"
                        required
                        placeholder="name@company.com"
                        className="pl-9"
                        value={email}
                        onChange={(event) => setEmail(event.target.value)}
                      />
                    </div>
                    <Button type="submit" disabled={add.isPending}>
                      <UserPlus aria-hidden />
                      Add member
                    </Button>
                  </div>
                </div>
              </form>
            )}
            <section className="overflow-hidden rounded-xl border bg-card">
              <h2 className="border-b px-4 py-3.5 text-sm font-semibold">Members</h2>
              {members.isPending ? (
                <DataState kind="loading" />
              ) : members.isError ? (
                <DataState
                  kind="error"
                  title="Couldn't load members"
                  detail={members.error.message}
                  onRetry={() => void members.refetch()}
                />
              ) : (
                <div className="relative overflow-x-auto">
                  <table className="w-full text-left text-[13px]">
                    <thead>
                      <tr className="h-9 border-b font-mono text-[11px] text-subtle uppercase">
                        {['Member', 'Email', 'Role', 'Added', 'Actions'].map((column) => (
                          <th key={column} scope="col" className="px-4 font-normal">
                            {column === 'Actions' ? (
                              <span className="sr-only">{column}</span>
                            ) : (
                              column
                            )}
                          </th>
                        ))}
                      </tr>
                    </thead>
                    <tbody>
                      {members.data?.items?.map((member) => {
                        const self = member.userId === me?.user?.id;
                        const initials = member.displayName
                          ?.split(/\s+/)
                          .slice(0, 2)
                          .map((word) => word[0])
                          .join('')
                          .toUpperCase();
                        return (
                          <tr key={member.userId} className="h-12 border-b last:border-b-0">
                            <td className="px-4">
                              <div className="flex items-center gap-2 whitespace-nowrap">
                                <span className="grid size-7 place-items-center rounded-full bg-surface-2 text-xs">
                                  {initials}
                                </span>
                                {member.displayName}
                                {self && <span className="text-muted-foreground">(you)</span>}
                                {member.owner && <Badge variant="tag">Owner</Badge>}
                              </div>
                            </td>
                            <td className="px-4 font-mono text-xs text-muted-foreground">
                              {member.email}
                            </td>
                            <td className="px-4">
                              {self ? (
                                <Badge variant="tag">{me?.roles?.map(roleLabel).join(' · ')}</Badge>
                              ) : (
                                <span aria-label="Role unavailable">—</span>
                              )}
                            </td>
                            <td className="px-4 whitespace-nowrap">
                              <RelativeTime at={member.owner ? undefined : member.addedAt} />
                            </td>
                            <td className="px-4 text-right">
                              {owner && !member.owner && member.userId && (
                                <Button
                                  variant="ghost"
                                  size="sm"
                                  className="text-rose"
                                  aria-label={`Remove ${member.displayName}`}
                                  onClick={() =>
                                    confirm({
                                      name: member.displayName ?? '',
                                      userId: member.userId,
                                    })
                                  }
                                >
                                  <UserMinus aria-hidden />
                                  Remove
                                </Button>
                              )}
                            </td>
                          </tr>
                        );
                      })}
                    </tbody>
                  </table>
                </div>
              )}
              {Number(members.data?.totalPages) > 1 && (
                <nav aria-label="Member pages" className="flex justify-end gap-2 border-t p-2">
                  <Button
                    size="sm"
                    variant="secondary"
                    disabled={page <= 0}
                    onClick={() => setPage(page - 1)}
                  >
                    Previous
                  </Button>
                  <Button
                    size="sm"
                    variant="secondary"
                    disabled={page + 1 >= Number(members.data?.totalPages)}
                    onClick={() => setPage(page + 1)}
                  >
                    Next
                  </Button>
                </nav>
              )}
            </section>
            <p className="text-xs text-muted-foreground">
              Only the owner can add or remove members.
            </p>
          </div>
          <aside className="h-fit rounded-xl border bg-card">
            <h2 className="border-b px-4 py-3.5 text-sm font-semibold">Organization</h2>
            <dl className="divide-y px-4 text-sm">
              {[
                ['Name', name],
                ['Owner', members.data?.items?.find((member) => member.owner)?.email ?? '—'],
                ['Projects', projects.data?.length ?? '—'],
                ['Active watches', activeWatches ?? '—'],
              ].map(([label, value]) => (
                <div key={label} className="flex justify-between gap-2 py-3">
                  <dt className="text-muted-foreground">{label}</dt>
                  <dd className="truncate font-mono text-xs">{value}</dd>
                </div>
              ))}
            </dl>
          </aside>
        </TabsContent>
      </Tabs>
      <Dialog
        open={confirmation !== null}
        onOpenChange={(open) => {
          if (!open && !remove.isPending) confirm(null);
        }}
      >
        <DialogContent>
          <DialogHeader>
            <DialogTitle>
              {confirmation?.userId ? 'Remove member?' : 'Delete organization?'}
            </DialogTitle>
            <DialogDescription>{confirmation?.name}</DialogDescription>
          </DialogHeader>
          <DialogFooter>
            <Button variant="ghost" disabled={remove.isPending} onClick={() => confirm(null)}>
              Cancel
            </Button>
            <Button
              variant="destructive"
              disabled={remove.isPending}
              onClick={() => {
                if (confirmation) remove.mutate(confirmation);
              }}
            >
              {confirmation?.userId ? 'Remove member' : 'Delete organization'}
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </div>
  );
}
