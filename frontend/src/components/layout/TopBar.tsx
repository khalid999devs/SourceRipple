import { Menu, Plus } from 'lucide-react';
import { Link, useLocation } from 'react-router';

import { Button } from '@/components/ui/form/button';
import { useMe } from '@/features/auth/api';
import { hasRole } from '@/lib/roles';
import { useUiStore } from '@/stores/ui-store';

import { Breadcrumbs } from './top-bar/Breadcrumbs';
import { ProjectSwitcher } from './top-bar/ProjectSwitcher';
import { SearchTrigger } from './top-bar/SearchTrigger';

export function TopBar() {
  const { data: me } = useMe();
  const { pathname } = useLocation();
  const setMobileNavOpen = useUiStore((state) => state.setMobileNavOpen);
  const canCreateWatch = hasRole(me?.roles, 'MAINTAINER');
  const isDetail = /^\/app\/(projects|watches|changes)\/[^/]+/.test(pathname);

  return (
    <header className="sticky top-0 z-30 flex h-14 shrink-0 items-center gap-2 border-b bg-background/70 px-3 backdrop-blur md:grid md:grid-cols-3 md:gap-3 md:px-6">
      <Button
        variant="ghost"
        size="icon"
        className="md:hidden"
        aria-label="Open navigation"
        onClick={() => setMobileNavOpen(true)}
      >
        <Menu aria-hidden />
      </Button>

      <div className="hidden min-w-0 items-center md:flex">
        {isDetail ? <Breadcrumbs /> : <ProjectSwitcher />}
      </div>

      <div className="flex min-w-0 flex-1 justify-center">
        <SearchTrigger />
      </div>
      {canCreateWatch && (
        <div className="flex justify-end">
          <Button asChild size="sm" variant="secondary">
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
