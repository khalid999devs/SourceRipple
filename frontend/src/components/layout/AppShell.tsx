import { useEffect } from 'react';
import { Outlet, useMatch } from 'react-router';

import { OfflineBanner } from '@/components/shared/OfflineBanner';
import { useDocumentTitle } from '@/hooks/useDocumentTitle';
import { useRouteCrumbs } from '@/hooks/useRouteCrumbs';

import { Sidebar } from './Sidebar';
import { MobileSidebar } from './sidebar/MobileSidebar';
import { TopBar } from './TopBar';

export function AppShell() {
  const onboarding = useMatch('/app/onboarding');
  const crumbs = useRouteCrumbs();

  useDocumentTitle(crumbs.at(-1)?.label ?? '');

  useEffect(() => {
    const root = document.documentElement;
    root.dataset.surface = 'workspace';

    return () => {
      delete root.dataset.surface;
    };
  }, []);

  if (onboarding) return <Outlet />;

  return (
    <div className="flex flex-1">
      <Sidebar />
      <MobileSidebar />
      <div className="flex min-w-0 flex-1 flex-col">
        <OfflineBanner />
        <TopBar />
        <main className="flex flex-1 flex-col">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
