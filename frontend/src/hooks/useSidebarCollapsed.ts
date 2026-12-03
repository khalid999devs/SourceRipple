import { usePreferencesStore } from '@/stores/preferences-store';

import { useMediaQuery } from './useMediaQuery';

/** The sidebar folds to icons on narrow screens or when the user collapses it. */
export function useSidebarCollapsed() {
  const preferCollapsed = usePreferencesStore((state) => state.sidebarCollapsed);
  const wide = useMediaQuery('(min-width: 1024px)');
  return { collapsed: preferCollapsed || !wide, wide };
}
