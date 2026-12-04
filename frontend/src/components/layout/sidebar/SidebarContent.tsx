import { useMe } from '@/features/auth/api';
import { features } from '@/app/features';
import { NotificationBell } from '@/features/notifications/components/NotificationBell';
import { hasRole } from '@/lib/roles';

import { NAV_GROUPS } from './nav-items';
import { OrganizationSwitcher } from './OrganizationSwitcher';
import { SidebarItem } from './SidebarItem';
import { UserMenu } from './UserMenu';

interface SidebarContentProps {
  collapsed: boolean;
  onNavigate?: () => void;
}

export function SidebarContent({ collapsed, onNavigate }: SidebarContentProps) {
  const { data: me } = useMe();
  const inOrganization = Boolean(me?.organizations?.length);

  return (
    <>
      {/* As tall as the shell's inset, border and top bar, so the switcher sits on the top bar's line. */}
      <div className="px-3 pt-2.5 pb-1.5 min-[721px]:flex min-[721px]:h-[calc(3.5rem+1px)] min-[721px]:shrink-0 min-[721px]:items-center min-[721px]:pt-2 min-[721px]:pb-0">
        <OrganizationSwitcher collapsed={collapsed} />
      </div>

      {/* The same top padding as a page, so the first item lines up with the page title. */}
      <nav
        aria-label="Main"
        className="flex flex-1 flex-col overflow-y-auto px-3 pb-3 min-[721px]:pt-5 lg:pt-6"
      >
        {NAV_GROUPS.map((group, index) => {
          const items = group.items.filter(
            (item) =>
              (!item.role || hasRole(me?.roles, item.role)) &&
              (inOrganization || item.withoutOrganization),
          );
          if (!items.length) return null;

          return (
            <div key={group.label ?? index} className="flex flex-col gap-px">
              {group.label &&
                (collapsed ? (
                  <hr className="mx-2 my-3 border-hairline" />
                ) : (
                  <p className="px-2 pt-4 pb-1 text-xs text-subtle">{group.label}</p>
                ))}
              {items.map((item) => (
                <SidebarItem
                  key={item.to}
                  to={item.to}
                  label={item.label}
                  icon={item.icon}
                  end={item.end}
                  collapsed={collapsed}
                  onNavigate={onNavigate}
                />
              ))}
              {index === 0 && features.inAppNotifications && (
                <NotificationBell collapsed={collapsed} onNavigate={onNavigate} />
              )}
            </div>
          );
        })}
      </nav>

      <div className="px-3 pb-3">
        <UserMenu collapsed={collapsed} />
      </div>
    </>
  );
}
