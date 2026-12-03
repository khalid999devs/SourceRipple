import { Bell, Settings } from 'lucide-react';

import { useMe } from '@/features/auth/api';
import { hasRole } from '@/lib/roles';

import { MAIN_NAV } from './nav-items';
import { OrganizationSwitcher } from './OrganizationSwitcher';
import { SidebarItem } from './SidebarItem';
import { UserMenu } from './UserMenu';

interface SidebarContentProps {
  collapsed: boolean;
  onNavigate?: () => void;
}

export function SidebarContent({ collapsed, onNavigate }: SidebarContentProps) {
  const { data: me } = useMe();
  const items = MAIN_NAV.filter((item) => !item.role || hasRole(me?.roles, item.role));

  return (
    <>
      <div className="border-b p-2">
        <OrganizationSwitcher collapsed={collapsed} />
      </div>

      <nav aria-label="Main" className="flex flex-1 flex-col gap-1 overflow-y-auto p-2">
        {!collapsed && <p className="text-fg-subtle px-3.5 pt-2 pb-1 text-xs">Main navigation</p>}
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
      </nav>

      <div className="flex flex-col gap-1 border-t p-2">
        {!collapsed && <p className="text-fg-subtle px-3.5 pt-2 pb-1 text-xs">Other</p>}
        <SidebarItem
          to="/app/notifications"
          label="Notifications"
          icon={Bell}
          collapsed={collapsed}
          onNavigate={onNavigate}
        />
        <SidebarItem
          to="/app/settings"
          label="Settings"
          icon={Settings}
          collapsed={collapsed}
          onNavigate={onNavigate}
        />
        <UserMenu collapsed={collapsed} />
      </div>
    </>
  );
}
