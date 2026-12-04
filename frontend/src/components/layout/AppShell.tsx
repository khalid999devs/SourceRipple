import { useEffect } from 'react';
import { Outlet, useMatch } from 'react-router';

import { features } from '@/app/features';
import { CommandPalette } from '@/components/shared/command/CommandPalette';
import { ShortcutSheet } from '@/components/shared/command/ShortcutSheet';
import { OfflineBanner } from '@/components/shared/OfflineBanner';
import { useDocumentTitle } from '@/hooks/useDocumentTitle';
import { useRouteCrumbs } from '@/hooks/useRouteCrumbs';
import { useShortcuts } from '@/hooks/useShortcuts';
import { useApplyTheme } from '@/hooks/useTheme';

import { Sidebar } from './Sidebar';
import { MobileSidebar } from './sidebar/MobileSidebar';
import { TopBar } from './TopBar';

export function AppShell() {
  const onboarding = useMatch('/app/onboarding');
  const crumbs = useRouteCrumbs();

  useDocumentTitle(crumbs.at(-1)?.label ?? '');
  useShortcuts();
  useApplyTheme();

  useEffect(() => {
    const root = document.documentElement;
    root.dataset.surface = 'workspace';

    return () => {
      delete root.dataset.surface;
    };
  }, []);

  if (onboarding) return <Outlet />;

  return (
    <div className="flex h-dvh overflow-hidden">
      <a
        href="#app-main"
        className="sr-only focus:not-sr-only focus:fixed focus:top-3 focus:left-3 focus:z-50 focus:rounded-md focus:bg-primary-solid focus:px-3 focus:py-2 focus:text-xs focus:font-medium focus:text-primary-foreground"
      >
        Skip to content
      </a>
      <Sidebar />
      <MobileSidebar />
      <div className="flex min-w-0 flex-1 flex-col min-[721px]:py-2 min-[721px]:pr-2">
        <div className="flex min-h-0 flex-1 flex-col overflow-hidden bg-surface-1 min-[721px]:rounded-xl min-[721px]:border">
          <OfflineBanner />
          <TopBar />
          <main
            id="app-main"
            tabIndex={-1}
            className="flex flex-1 flex-col overflow-y-auto outline-none"
          >
            <Outlet />
          </main>
        </div>
      </div>
      {features.commandPaletteAndShortcuts && (
        <>
          <CommandPalette />
          <ShortcutSheet />
        </>
      )}
    </div>
  );
}
