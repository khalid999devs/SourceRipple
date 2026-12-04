import { useSidebarCollapsed } from '@/hooks/useSidebarCollapsed';
import { cn } from '@/lib/utils';

import { SidebarContent } from './sidebar/SidebarContent';

export function Sidebar() {
  const { collapsed } = useSidebarCollapsed();

  return (
    <aside
      className={cn(
        'hidden h-dvh shrink-0 flex-col transition-[width] duration-200 min-[721px]:flex',
        collapsed ? 'w-16' : 'w-[244px]',
      )}
    >
      <SidebarContent collapsed={collapsed} />
    </aside>
  );
}
