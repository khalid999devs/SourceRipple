import type { ThemePreference } from '@/stores/preferences-store';

export type Theme = 'light' | 'dark';

export const LIGHT_QUERY = '(prefers-color-scheme: light)';

const BROWSER_COLOR: Record<Theme, string> = { dark: '#08090a', light: '#f7f7f8' };

export function resolveTheme(preference: ThemePreference, systemPrefersLight: boolean): Theme {
  if (preference === 'system') {
    return systemPrefersLight ? 'light' : 'dark';
  }
  return preference;
}

/** Puts the theme class on <html> and keeps the browser's own colours in step with it. */
export function applyTheme(theme: Theme): void {
  const root = document.documentElement;
  root.classList.toggle('dark', theme === 'dark');
  root.classList.toggle('light', theme === 'light');
  document.querySelector('meta[name="color-scheme"]')?.setAttribute('content', theme);
  document.querySelector('meta[name="theme-color"]')?.setAttribute('content', BROWSER_COLOR[theme]);
}
