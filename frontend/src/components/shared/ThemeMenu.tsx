import { Moon, Sun } from 'lucide-react';

import { isThemePreference, THEME_OPTIONS } from '@/components/shared/theme-options';
import { Button } from '@/components/ui/form/button';
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuRadioGroup,
  DropdownMenuRadioItem,
  DropdownMenuTrigger,
} from '@/components/ui/overlay/dropdown-menu';
import { useResolvedTheme } from '@/hooks/useTheme';
import { cn } from '@/lib/utils';
import { usePreferencesStore } from '@/stores/preferences-store';

/** The theme switch for pages outside the app, where there is no user menu to hold it. */
export function ThemeMenu({ className }: { className?: string }) {
  const theme = usePreferencesStore((state) => state.theme);
  const setTheme = usePreferencesStore((state) => state.setTheme);
  const Icon = useResolvedTheme() === 'dark' ? Moon : Sun;

  return (
    <DropdownMenu>
      <DropdownMenuTrigger asChild>
        <Button variant="ghost" size="md" className={cn('w-8 px-0', className)} aria-label="Theme">
          <Icon aria-hidden />
        </Button>
      </DropdownMenuTrigger>
      <DropdownMenuContent align="end" className="w-36">
        <DropdownMenuRadioGroup
          value={theme}
          onValueChange={(value) => isThemePreference(value) && setTheme(value)}
        >
          {THEME_OPTIONS.map(({ value, label, icon: OptionIcon }) => (
            <DropdownMenuRadioItem key={value} value={value}>
              <OptionIcon aria-hidden />
              {label}
            </DropdownMenuRadioItem>
          ))}
        </DropdownMenuRadioGroup>
      </DropdownMenuContent>
    </DropdownMenu>
  );
}
