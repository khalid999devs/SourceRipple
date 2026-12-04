import { BookOpen, ChevronsUpDown, GitFork, LogOut, UserRound } from 'lucide-react';
import { Link } from 'react-router';

import { isThemePreference, THEME_OPTIONS } from '@/components/shared/theme-options';
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuLabel,
  DropdownMenuRadioGroup,
  DropdownMenuRadioItem,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from '@/components/ui/overlay/dropdown-menu';
import { useLogout, useMe } from '@/features/auth/api';
import { cn } from '@/lib/utils';
import { usePreferencesStore } from '@/stores/preferences-store';

import { GITHUB_URL } from './nav-items';

interface UserMenuProps {
  collapsed: boolean;
}

function initialsOf(name: string): string {
  return name
    .split(/\s+/)
    .filter(Boolean)
    .slice(0, 2)
    .map((part) => part.charAt(0).toUpperCase())
    .join('');
}

export function UserMenu({ collapsed }: UserMenuProps) {
  const { data: me } = useMe();
  const logout = useLogout();
  const theme = usePreferencesStore((state) => state.theme);
  const setTheme = usePreferencesStore((state) => state.setTheme);
  const displayName = me?.user?.displayName ?? '';
  const email = me?.user?.email ?? '';
  const roles =
    me?.roles?.map((role) => role.charAt(0) + role.slice(1).toLowerCase()).join(' · ') ?? '';

  return (
    <DropdownMenu>
      <DropdownMenuTrigger
        aria-label="Account menu"
        className={cn(
          'flex h-10 w-full items-center gap-2 rounded-md px-2 text-left text-[13px] transition-colors duration-150 hover:bg-surface-2',
          collapsed && 'justify-center px-0',
        )}
      >
        <span className="grid size-6 shrink-0 place-items-center rounded-full bg-surface-3 text-[10px] font-medium">
          {initialsOf(displayName) || <UserRound aria-hidden className="size-4" />}
        </span>
        {!collapsed && (
          <>
            <span className="flex min-w-0 flex-1 flex-col leading-tight">
              <span className="truncate font-medium">{displayName}</span>
              <span className="truncate text-xs text-muted-foreground">{roles}</span>
            </span>
            <ChevronsUpDown aria-hidden className="size-4 shrink-0 text-muted-foreground" />
          </>
        )}
      </DropdownMenuTrigger>
      <DropdownMenuContent side="top" align="start" className="w-56">
        <DropdownMenuLabel className="flex flex-col gap-0.5">
          <span className="truncate">{displayName}</span>
          <span className="truncate text-xs font-normal text-muted-foreground">{email}</span>
        </DropdownMenuLabel>
        <DropdownMenuItem asChild>
          <Link to="/app/settings">
            <UserRound aria-hidden />
            Profile
          </Link>
        </DropdownMenuItem>
        <DropdownMenuItem asChild>
          <a href={GITHUB_URL + '#readme'} target="_blank" rel="noreferrer">
            <BookOpen aria-hidden />
            Docs
          </a>
        </DropdownMenuItem>
        <DropdownMenuItem asChild>
          <a href={GITHUB_URL} target="_blank" rel="noreferrer">
            <GitFork aria-hidden />
            GitHub
          </a>
        </DropdownMenuItem>
        <DropdownMenuSeparator />
        <DropdownMenuLabel className="text-xs font-normal text-muted-foreground">
          Theme
        </DropdownMenuLabel>
        <DropdownMenuRadioGroup
          value={theme}
          onValueChange={(value) => isThemePreference(value) && setTheme(value)}
        >
          {THEME_OPTIONS.map(({ value, label, icon: Icon }) => (
            <DropdownMenuRadioItem
              key={value}
              value={value}
              onSelect={(event) => event.preventDefault()}
            >
              <Icon aria-hidden />
              {label}
            </DropdownMenuRadioItem>
          ))}
        </DropdownMenuRadioGroup>
        <DropdownMenuSeparator />
        <DropdownMenuItem disabled={logout.isPending} onSelect={() => logout.mutate()}>
          <LogOut aria-hidden />
          Log out
        </DropdownMenuItem>
      </DropdownMenuContent>
    </DropdownMenu>
  );
}
