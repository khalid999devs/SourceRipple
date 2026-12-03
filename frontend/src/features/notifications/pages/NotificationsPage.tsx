import { Button } from '@/components/ui/form/button';

import { useMarkAllNotificationsRead, useNotifications } from '../api';
import { NotificationList } from '../components/NotificationList';

export function NotificationsPage() {
  const { data, isLoading, isError, error, refetch } = useNotifications();
  const markAll = useMarkAllNotificationsRead();

  const items = data?.items ?? [];
  const unreadCount = data?.unreadCount ?? 0;

  return (
    <div className="mx-auto w-full max-w-[1440px] px-4 py-5 lg:px-8 lg:py-7">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-[22px] font-semibold">Notifications</h1>
          <p className="mt-1 text-sm text-muted-foreground">
            {unreadCount} unread across impacts, source changes, and delivery health.
          </p>
        </div>
        <Button
          type="button"
          variant="secondary"
          size="sm"
          disabled={unreadCount === 0 || markAll.isPending}
          onClick={() => markAll.mutate()}
        >
          Mark all read
        </Button>
      </div>

      <section className="mt-6 max-w-3xl overflow-hidden rounded-xl border bg-card">
        <NotificationList
          items={items}
          isLoading={isLoading}
          isError={isError}
          errorMessage={error instanceof Error ? error.message : undefined}
          onRetry={() => void refetch()}
        />
      </section>
    </div>
  );
}
