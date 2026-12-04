import { useLayoutEffect, useSyncExternalStore } from 'react';

import { applyTheme, LIGHT_QUERY, resolveTheme, type Theme } from '@/lib/theme';
import { usePreferencesStore } from '@/stores/preferences-store';

function subscribe(onChange: () => void) {
  const query = window.matchMedia(LIGHT_QUERY);
  query.addEventListener('change', onChange);
  return () => query.removeEventListener('change', onChange);
}

function systemPrefersLight() {
  return window.matchMedia(LIGHT_QUERY).matches;
}

/** The theme the user picked, with "system" resolved to light or dark. */
export function useResolvedTheme(): Theme {
  const preference = usePreferencesStore((state) => state.theme);
  const prefersLight = useSyncExternalStore(subscribe, systemPrefersLight, () => false);
  return resolveTheme(preference, prefersLight);
}

/** Keeps every page, from the landing page to the app, in the theme the user picked. */
export function useApplyTheme(): void {
  const theme = useResolvedTheme();

  useLayoutEffect(() => {
    applyTheme(theme);
  }, [theme]);
}
