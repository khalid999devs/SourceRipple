import { Bell } from 'lucide-react';
import { useState } from 'react';
import { Link } from 'react-router';

import { SidebarTooltip } from '@/components/layout/sidebar/SidebarItem';
import { Button } from '@/components/ui/form/button';
import { Popover, PopoverContent, PopoverTrigger } from '@/components/ui/overlay/popover';
import { cn } from '@/lib/utils';

import { useMarkAllNotificationsRead, useNotifications } from '../api';
import { NotificationList } from './NotificationList';

interface NotificationBellProps {
  collapsed: boolean;
  onNavigate?: () => void;
}

export function NotificationBell({ collapsed, onNavigate }: NotificationBellProps) {
  const [open, setOpen] = useState(false);
  const { data, isLoading, isError, error, refetch } = useNotifications();
  const markAll = useMarkAllNotificationsRead();

  const items = data?.items ?? [];
  const unreadCount = data?.unreadCount ?? 0;

  return (
    <Popover open={open} onOpenChange={setOpen}>
      <SidebarTooltip
        label={unreadCount > 0 ? `Notifications (${unreadCount} unread)` : 'Notifications'}
        collapsed={collapsed}
      >
        <PopoverTrigger asChild>
          <button
            type="button"
            aria-label={unreadCount > 0 ? `Notifications, ${unreadCount} unread` : 'Notifications'}
            className={cn(
              'relative flex h-[30px] w-full items-center gap-2.5 rounded-md px-2 text-[13px] text-foreground/80 transition-colors duration-150 hover:bg-surface-2 hover:text-foreground',
              collapsed && 'justify-center px-0',
            )}
          >
            <Bell
              aria-hidden="true"
              strokeWidth={1.75}
              className="size-4 shrink-0 text-muted-foreground"
            />
            <span className={cn('truncate', collapsed && 'sr-only')}>Notifications</span>
            {unreadCount > 0 &&
              (collapsed ? (
                <span
                  aria-hidden="true"
                  className="absolute top-1.5 right-1.5 size-1.5 rounded-full bg-primary"
                />
              ) : (
                <span aria-hidden="true" className="ml-auto text-xs text-muted-foreground">
                  {unreadCount}
                </span>
              ))}
          </button>
        </PopoverTrigger>
      </SidebarTooltip>
      <PopoverContent
        side="right"
        align="end"
        sideOffset={10}
        className="w-96 max-w-[calc(100vw-2rem)] overflow-hidden rounded-2xl border bg-surface-1 p-0 shadow-card"
      >
        <div className="flex items-center justify-between border-b px-4 py-3">
          <div className="flex items-center gap-2">
            <h2 className="text-[13px] font-semibold">Notifications</h2>
            <span className="font-mono text-[11px] text-muted-foreground">
              {unreadCount} unread
            </span>
          </div>
          <Button
            type="button"
            variant="ghost"
            size="sm"
            disabled={unreadCount === 0 || markAll.isPending}
            onClick={() => markAll.mutate()}
          >
            Mark all read
          </Button>
        </div>

        <NotificationList
          items={items.slice(0, 12)}
          isLoading={isLoading}
          isError={isError}
          errorMessage={error instanceof Error ? error.message : undefined}
          onRetry={() => void refetch()}
          onSelect={() => {
            setOpen(false);
            onNavigate?.();
          }}
          maxHeightClass="max-h-96"
        />

        <div className="border-t px-4 py-2 text-right">
          <Link
            to="/app/notifications"
            onClick={() => {
              setOpen(false);
              onNavigate?.();
            }}
            className="text-xs font-medium text-primary hover:underline"
          >
            View all notifications
          </Link>
        </div>
      </PopoverContent>
    </Popover>
  );
}
