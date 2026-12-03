import {
  Blocks,
  FileDiff,
  Folder,
  Globe,
  Inbox,
  LayoutGrid,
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
}

export const MAIN_NAV: readonly NavItem[] = [
  { to: '/app', label: 'Overview', icon: LayoutGrid, end: true },
  { to: '/app/projects', label: 'Projects', icon: Folder },
  { to: '/app/watches', label: 'Sources', icon: Globe },
  { to: '/app/changes', label: 'Changes', icon: FileDiff },
  { to: '/app/dependencies', label: 'Dependency Map', icon: Workflow },
  { to: '/app/impacts', label: 'Impact Inbox', icon: Inbox },
  { to: '/app/integrations', label: 'Integrations', icon: Blocks },
  { to: '/app/admin', label: 'Admin', icon: ShieldCheck, role: 'ADMIN' },
];

export const GITHUB_URL = 'https://github.com/khalid999devs/SourceRipple';
