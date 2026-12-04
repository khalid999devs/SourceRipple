import { Menu, PanelLeft, Plus } from 'lucide-react';
import { Link, useLocation } from 'react-router';

import { features } from '@/app/features';
import { BrandIcon } from '@/components/shared/BrandIcon';
import { Button } from '@/components/ui/form/button';
import { useMe } from '@/features/auth/api';
import { useSidebarCollapsed } from '@/hooks/useSidebarCollapsed';
import { hasRole } from '@/lib/roles';
import { usePreferencesStore } from '@/stores/preferences-store';
import { useUiStore } from '@/stores/ui-store';

import { Breadcrumbs } from './top-bar/Breadcrumbs';
import { ProjectSwitcher } from './top-bar/ProjectSwitcher';
import { SearchTrigger } from './top-bar/SearchTrigger';

export function TopBar() {
  const { data: me } = useMe();
  const { pathname } = useLocation();
  const setMobileNavOpen = useUiStore((state) => state.setMobileNavOpen);
  const canCreateWatch = hasRole(me?.roles, 'MAINTAINER');
  const inOrganization = Boolean(me?.organizations?.length);
  const toggleSidebar = usePreferencesStore((state) => state.toggleSidebar);
  const { collapsed, wide } = useSidebarCollapsed();
  const isDetail = /^\/app\/(projects|watches|changes)\/[^/]+/.test(pathname);

  return (
    <header className="flex h-12 shrink-0 items-center gap-2 border-b px-4 min-[721px]:grid min-[721px]:grid-cols-3 min-[721px]:gap-3 min-[721px]:px-5">
      <Link
        to="/app"
        className="mr-auto flex items-center gap-2 text-sm font-semibold min-[721px]:hidden"
      >
        <BrandIcon size={20} />
        SourceRipple
      </Link>

      <div className="hidden min-w-0 items-center gap-1 min-[721px]:flex">
        {wide && (
          <button
            type="button"
            onClick={toggleSidebar}
            aria-expanded={!collapsed}
            aria-label={collapsed ? 'Expand sidebar' : 'Collapse sidebar'}
            className="-ml-1.5 grid size-7 shrink-0 place-items-center rounded-md text-muted-foreground transition-colors duration-150 hover:bg-surface-2 hover:text-foreground"
          >
            <PanelLeft aria-hidden className="size-4" />
          </button>
        )}
        {isDetail ? <Breadcrumbs /> : inOrganization && <ProjectSwitcher />}
      </div>

      <div className="flex min-w-0 justify-center">
        {features.commandPaletteAndShortcuts && <SearchTrigger />}
      </div>
      <Button
        variant="ghost"
        size="icon"
        className="min-[721px]:hidden"
        aria-label="Open navigation"
        onClick={() => setMobileNavOpen(true)}
      >
        <Menu aria-hidden className="size-5" />
      </Button>
      {canCreateWatch && (
        <div className="hidden justify-end min-[721px]:flex">
          <Button asChild size="md">
            <Link to="/app/watches/new">
              <Plus aria-hidden />
              New watch
            </Link>
          </Button>
        </div>
      )}
    </header>
  );
}
