import { THEME_OPTIONS } from '@/components/shared/theme-options';
import { usePreferencesStore } from '@/stores/preferences-store';

export function ThemePicker() {
  const theme = usePreferencesStore((state) => state.theme);
  const setTheme = usePreferencesStore((state) => state.setTheme);

  return (
    <fieldset className="grid grid-cols-3 gap-2">
      <legend className="sr-only">Theme</legend>
      {THEME_OPTIONS.map(({ value, label, icon: Icon }) => (
        <label
          key={value}
          className="flex h-9 cursor-pointer items-center justify-center gap-2 rounded-md border border-input text-sm outline-offset-2 transition-colors duration-150 hover:bg-surface-2 has-checked:border-primary has-checked:bg-primary-soft has-checked:text-primary has-focus-visible:outline-2 has-focus-visible:outline-ring"
        >
          <input
            type="radio"
            name="theme"
            value={value}
            checked={theme === value}
            onChange={() => setTheme(value)}
            className="sr-only"
          />
          <Icon aria-hidden className="size-4" />
          {label}
        </label>
      ))}
    </fieldset>
  );
}
