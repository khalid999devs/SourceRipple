import {
  Blocks,
  FileDiff,
  Folder,
  Globe,
  Inbox,
  LayoutGrid,
  Settings,
  ShieldCheck,
  Workflow,
  type LucideIcon,
} from 'lucide-react';

import type { Role } from '@/lib/roles';

export interface NavItem {
  to: string;
  label: string;
  icon: LucideIcon;
  end?: boolean;
  role?: Role;
  // Shown even when the user is not in any organization yet.
  withoutOrganization?: boolean;
}

export interface NavGroup {
  label?: string;
  items: readonly NavItem[];
}

export const NAV_GROUPS: readonly NavGroup[] = [
  {
    items: [
      { to: '/app', label: 'Overview', icon: LayoutGrid, end: true },
      { to: '/app/impacts', label: 'Inbox', icon: Inbox },
    ],
  },
  {
    label: 'Workspace',
    items: [
      { to: '/app/projects', label: 'Projects', icon: Folder },
      { to: '/app/watches', label: 'Sources', icon: Globe },
      { to: '/app/changes', label: 'Changes', icon: FileDiff },
      { to: '/app/dependencies', label: 'Dependencies', icon: Workflow },
      { to: '/app/integrations', label: 'Integrations', icon: Blocks },
    ],
  },
  {
    label: 'Instance',
    items: [
      {
        to: '/app/admin',
        label: 'Admin',
        icon: ShieldCheck,
        role: 'ADMIN',
        withoutOrganization: true,
      },
      { to: '/app/settings', label: 'Settings', icon: Settings },
    ],
  },
];

export const GITHUB_URL = 'https://github.com/khalid999devs/SourceRipple';
