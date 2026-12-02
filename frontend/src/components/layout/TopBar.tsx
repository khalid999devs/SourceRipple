import { Menu, Plus } from 'lucide-react';
import { Link, useLocation } from 'react-router';

import { BrandIcon } from '@/components/shared/BrandIcon';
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
    <header className="sticky top-0 z-30 flex h-[52px] shrink-0 items-center gap-2 border-b bg-background/70 px-4 backdrop-blur min-[721px]:grid min-[721px]:grid-cols-3 min-[721px]:gap-3 min-[721px]:px-6">
      <Link
        to="/app"
        className="mr-auto flex items-center gap-2 text-sm font-semibold min-[721px]:hidden"
      >
        <BrandIcon size={20} />
        SourceRipple
      </Link>

      <div className="hidden min-w-0 items-center min-[721px]:flex">
        {isDetail ? <Breadcrumbs /> : <ProjectSwitcher />}
      </div>

      <div className="flex min-w-0 justify-center">
        <SearchTrigger />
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
