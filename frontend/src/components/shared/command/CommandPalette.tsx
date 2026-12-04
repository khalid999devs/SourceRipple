import * as DialogPrimitive from '@radix-ui/react-dialog';
import { useMutation, useQueries, useQueryClient } from '@tanstack/react-query';
import { Command } from 'cmdk';
import {
  Building2,
  FileDiff,
  FolderKanban,
  Globe,
  Inbox,
  LayoutDashboard,
  Network,
  Plus,
  RefreshCw,
  Settings,
  Workflow,
} from 'lucide-react';
import type { ComponentProps, ReactNode } from 'react';
import { useNavigate } from 'react-router';
import { toast } from 'sonner';

import { THEME_OPTIONS } from '@/components/shared/theme-options';
import { useMe } from '@/features/auth/api';
import { projectChanges } from '@/features/changes/api';
import { projectWatches } from '@/features/projects/api';
import { useProjectScope } from '@/features/projects/useProjectScope';
import { api } from '@/lib/api/client';
import { hasRole } from '@/lib/roles';
import { usePreferencesStore } from '@/stores/preferences-store';
import { useUiStore } from '@/stores/ui-store';

const PAGES = [
  { label: 'Overview', to: '/app', icon: LayoutDashboard, keys: 'g o' },
  { label: 'Open Impact Inbox', to: '/app/impacts', icon: Inbox, keys: 'g i' },
  { label: 'Projects', to: '/app/projects', icon: FolderKanban, keys: 'g p' },
  { label: 'Sources', to: '/app/watches', icon: Globe },
  { label: 'Changes', to: '/app/changes', icon: FileDiff },
  { label: 'Dependencies', to: '/app/dependencies', icon: Network },
  { label: 'Integrations', to: '/app/integrations', icon: Workflow },
  { label: 'Settings', to: '/app/settings', icon: Settings },
];

const RECENT_CHANGES = 8;

function host(url: string | undefined): string {
  try {
    return url ? new URL(url).host + new URL(url).pathname.replace(/\/$/, '') : '';
  } catch {
    return url ?? '';
  }
}

export function CommandPalette() {
  const open = useUiStore((state) => state.commandPaletteOpen);
  const setOpen = useUiStore((state) => state.setCommandPaletteOpen);

  return (
    <DialogPrimitive.Root open={open} onOpenChange={setOpen}>
      <DialogPrimitive.Portal>
        <DialogPrimitive.Overlay className="fixed inset-0 z-50 bg-black/50 data-[state=open]:animate-dialog-in" />
        <DialogPrimitive.Content
          aria-describedby={undefined}
          className="fixed top-[14vh] left-1/2 z-50 w-[min(640px,calc(100%-2rem))] -translate-x-1/2 overflow-hidden rounded-xl border bg-surface-1 shadow-card data-[state=open]:animate-dialog-in"
        >
          <DialogPrimitive.Title className="sr-only">Command palette</DialogPrimitive.Title>
          {open && <Palette close={() => setOpen(false)} />}
        </DialogPrimitive.Content>
      </DialogPrimitive.Portal>
    </DialogPrimitive.Root>
  );
}

function Palette({ close }: { close: () => void }) {
  const navigate = useNavigate();
  const client = useQueryClient();
  const { data: me } = useMe();
  const { activeProjects } = useProjectScope();
  const activeOrganizationId = usePreferencesStore((state) => state.activeOrganizationId);
  const setActiveOrganization = usePreferencesStore((state) => state.setActiveOrganization);
  const theme = usePreferencesStore((state) => state.theme);
  const setTheme = usePreferencesStore((state) => state.setTheme);
  const canWrite = hasRole(me?.roles, 'MAINTAINER');

  const watches = useQueries({
    queries: activeProjects.map((project) => projectWatches(project.id ?? '')),
  }).flatMap((query) => query.data ?? []);
  const changes = useQueries({
    queries: activeProjects.map((project) => projectChanges(project.id ?? '')),
  })
    .flatMap((query, index) =>
      (query.data ?? []).map((change) => ({ ...change, projectId: activeProjects[index]?.id })),
    )
    .sort((a, b) => Date.parse(b.occurredAt ?? '') - Date.parse(a.occurredAt ?? ''))
    .slice(0, RECENT_CHANGES);

  const check = useMutation({
    mutationFn: async (watchId: string) =>
      (await api.POST('/api/v1/watches/{watchId}/check', { params: { path: { watchId } } })).data,
    onSuccess: async (result, watchId) => {
      toast.success(
        result?.outcome ? `Check finished: ${result.outcome.toLowerCase()}` : 'Check finished',
      );
      await client.invalidateQueries();
      navigate(`/app/watches/${watchId}`);
    },
    onError: (error) => toast.error(error.message),
  });

  function go(to: string) {
    close();
    navigate(to);
  }

  const organizations = me?.organizations ?? [];

  return (
    <Command loop label="Command palette" className="flex max-h-[min(520px,70vh)] flex-col">
      <Command.Input
        autoFocus
        placeholder="Search projects, sources, changes or actions…"
        className="h-12 w-full border-b bg-transparent px-4 text-[14px] outline-none placeholder:text-subtle"
      />
      <Command.List className="overflow-y-auto p-2">
        <Command.Empty className="px-3 py-6 text-center text-[13px] text-muted-foreground">
          No matches.
        </Command.Empty>

        <Group heading="Actions">
          {canWrite && (
            <Item onSelect={() => go('/app/watches/new')} icon={<Plus />} keys="n">
              New watch
            </Item>
          )}
          {PAGES.map(({ label, to, icon: Icon, keys }) => (
            <Item key={to} onSelect={() => go(to)} icon={<Icon />} keys={keys}>
              {label}
            </Item>
          ))}
        </Group>

        {activeProjects.length > 0 && (
          <Group heading="Projects">
            {activeProjects.map((project) => (
              <Item
                key={project.id}
                value={`project ${project.name}`}
                onSelect={() => go(`/app/projects/${project.id}`)}
                icon={<FolderKanban />}
              >
                {project.name}
              </Item>
            ))}
          </Group>
        )}

        {watches.length > 0 && (
          <Group heading="Sources">
            {watches.map((watch) => (
              <Item
                key={watch.watchId}
                value={`source ${watch.name ?? ''} ${watch.canonicalUrl ?? ''}`}
                onSelect={() => go(`/app/watches/${watch.watchId}`)}
                icon={<Globe />}
              >
                {watch.name || host(watch.canonicalUrl)}
              </Item>
            ))}
          </Group>
        )}

        {canWrite && watches.length > 0 && (
          <Group heading="Check now">
            {watches
              .filter((watch) => watch.status === 'ACTIVE')
              .map((watch) => (
                <Item
                  key={watch.watchId}
                  value={`check now ${watch.name ?? ''} ${watch.canonicalUrl ?? ''}`}
                  disabled={check.isPending}
                  onSelect={() => {
                    close();
                    toast.message(`Checking ${watch.name || host(watch.canonicalUrl)}…`);
                    check.mutate(watch.watchId ?? '');
                  }}
                  icon={<RefreshCw />}
                >
                  Check now on {watch.name || host(watch.canonicalUrl)}
                </Item>
              ))}
          </Group>
        )}

        {changes.length > 0 && (
          <Group heading="Recent changes">
            {changes.map((change) => (
              <Item
                key={change.changeId}
                value={`change ${change.canonicalUrl ?? ''} ${change.changeId}`}
                onSelect={() => go(`/app/changes/${change.changeId}?project=${change.projectId}`)}
                icon={<FileDiff />}
              >
                {host(change.canonicalUrl)}
                <span className="ml-auto text-xs text-subtle">
                  {change.sectionsChanged === 1
                    ? '1 section'
                    : `${change.sectionsChanged ?? 0} sections`}
                </span>
              </Item>
            ))}
          </Group>
        )}

        {organizations.length > 1 && (
          <Group heading="Switch organization">
            {organizations.map((organization) => (
              <Item
                key={organization.id}
                value={`organization ${organization.name}`}
                onSelect={() => {
                  setActiveOrganization(organization.id ?? null);
                  go('/app');
                }}
                icon={<Building2 />}
              >
                {organization.name}
                {organization.id === activeOrganizationId && (
                  <span className="ml-auto text-xs text-subtle">Current</span>
                )}
              </Item>
            ))}
          </Group>
        )}

        <Group heading="Theme">
          {THEME_OPTIONS.map(({ value, label, icon: Icon }) => (
            <Item
              key={value}
              value={`theme ${label}`}
              onSelect={() => {
                setTheme(value);
                close();
              }}
              icon={<Icon />}
            >
              {label} theme
              {value === theme && <span className="ml-auto text-xs text-subtle">Current</span>}
            </Item>
          ))}
        </Group>
      </Command.List>
    </Command>
  );
}

function Group({ heading, children }: { heading: string; children: ReactNode }) {
  return (
    <Command.Group
      heading={heading}
      className="mb-1 [&_[cmdk-group-heading]]:px-2 [&_[cmdk-group-heading]]:pt-2 [&_[cmdk-group-heading]]:pb-1 [&_[cmdk-group-heading]]:text-xs [&_[cmdk-group-heading]]:text-subtle"
    >
      {children}
    </Command.Group>
  );
}

function Item({
  children,
  icon,
  keys,
  ...props
}: {
  children: ReactNode;
  icon: ReactNode;
  keys?: string;
} & Omit<ComponentProps<typeof Command.Item>, 'children'>) {
  return (
    <Command.Item
      {...props}
      className="flex h-9 cursor-pointer items-center gap-2.5 rounded-md px-2 text-[13px] text-foreground/85 data-[disabled=true]:opacity-50 data-[selected=true]:bg-surface-3 data-[selected=true]:text-foreground [&_svg]:size-4 [&_svg]:shrink-0 [&_svg]:text-muted-foreground"
    >
      {icon}
      <span className="flex min-w-0 flex-1 items-center gap-2 truncate">{children}</span>
      {keys && (
        <kbd className="ml-auto rounded border bg-surface-2 px-1.5 font-mono text-[11px] text-muted-foreground">
          {keys}
        </kbd>
      )}
    </Command.Item>
  );
}
