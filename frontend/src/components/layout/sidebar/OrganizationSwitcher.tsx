import { Check, ChevronsUpDown, Plus } from 'lucide-react';
import { Link } from 'react-router';

import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuLabel,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from '@/components/ui/overlay/dropdown-menu';
import { features } from '@/app/features';
import { useMe } from '@/features/auth/api';
import { cn } from '@/lib/utils';
import { usePreferencesStore } from '@/stores/preferences-store';

interface OrganizationSwitcherProps {
  collapsed: boolean;
}

export function OrganizationSwitcher({ collapsed }: OrganizationSwitcherProps) {
  const { data: me } = useMe();
  const activeOrganizationId = usePreferencesStore((state) => state.activeOrganizationId);
  const setActiveOrganization = usePreferencesStore((state) => state.setActiveOrganization);

  const organizations = me?.organizations ?? [];
  const active =
    organizations.find((organization) => organization.id === activeOrganizationId) ??
    organizations[0];
  const name = active?.name ?? 'No organization';
  const badge = (
    <span className="grid size-5 shrink-0 place-items-center rounded-[5px] bg-primary-solid text-[11px] font-semibold text-primary-foreground">
      {name.charAt(0).toUpperCase()}
    </span>
  );

  // With one workspace per person there is nothing to switch to, so show the name only.
  if (!features.multipleOrganizations && organizations.length <= 1) {
    return (
      <div
        title={name}
        className={cn(
          'flex h-8 w-full items-center gap-2 px-2 text-[13px]',
          collapsed && 'justify-center px-0',
        )}
      >
        {badge}
        {!collapsed && <span className="min-w-0 flex-1 truncate font-medium">{name}</span>}
      </div>
    );
  }

  return (
    <DropdownMenu>
      <DropdownMenuTrigger
        aria-label={`Organization: ${name}`}
        className={cn(
          'flex h-8 w-full items-center gap-2 rounded-md px-2 text-left text-[13px] transition-colors duration-150 hover:bg-surface-2',
          collapsed && 'justify-center px-0',
        )}
      >
        {badge}
        {!collapsed && (
          <>
            <span className="min-w-0 flex-1 truncate font-medium">{name}</span>
            <ChevronsUpDown aria-hidden className="size-3.5 shrink-0 text-muted-foreground" />
          </>
        )}
      </DropdownMenuTrigger>
      <DropdownMenuContent align="start" className="w-56">
        <DropdownMenuLabel className="text-xs text-muted-foreground">
          Organizations
        </DropdownMenuLabel>
        {organizations.map((organization) => (
          <DropdownMenuItem
            key={organization.id}
            onSelect={() => setActiveOrganization(organization.id ?? null)}
          >
            <span className="min-w-0 flex-1 truncate">{organization.name}</span>
            {organization.id === active?.id && <Check aria-label="Active" />}
          </DropdownMenuItem>
        ))}
        {features.multipleOrganizations && (
          <>
            {organizations.length > 0 && <DropdownMenuSeparator />}
            <DropdownMenuItem asChild>
              <Link to="/app/onboarding">
                <Plus aria-hidden />
                New organization
              </Link>
            </DropdownMenuItem>
          </>
        )}
      </DropdownMenuContent>
    </DropdownMenu>
  );
}
