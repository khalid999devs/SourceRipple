import { GitCompareArrows, Inbox, TriangleAlert } from 'lucide-react';
import { Link } from 'react-router';

import { DataState } from '@/components/shared/data/DataState';
import { RelativeTime } from '@/components/shared/data/RelativeTime';
import { cn } from '@/lib/utils';

import {
  notificationHref,
  type NotificationItem,
  type NotificationKind,
  useMarkNotificationRead,
} from '../api';

const KIND_ICON: Record<NotificationKind, typeof Inbox> = {
  IMPACT_DETECTED: Inbox,
  SOURCE_CHANGED: GitCompareArrows,
  SOURCE_FAILING: TriangleAlert,
  WEBHOOK_FAILING: TriangleAlert,
};

const KIND_TONE: Record<NotificationKind, string> = {
  IMPACT_DETECTED: 'text-amber',
  SOURCE_CHANGED: 'text-sky',
  SOURCE_FAILING: 'text-rose',
  WEBHOOK_FAILING: 'text-rose',
};

interface NotificationListProps {
  items: NotificationItem[];
  isLoading: boolean;
  isError: boolean;
  errorMessage?: string;
  onRetry: () => void;
  onSelect?: () => void;
  maxHeightClass?: string;
}

export function NotificationList({
  items,
  isLoading,
  isError,
  errorMessage,
  onRetry,
  onSelect,
  maxHeightClass,
}: NotificationListProps) {
  const markRead = useMarkNotificationRead();

  if (isLoading) {
    return (
      <div className="p-3">
        <DataState kind="loading" />
      </div>
    );
  }

  if (isError) {
    return (
      <div className="p-3">
        <DataState
          kind="error"
          title="Could not load notifications"
          detail={errorMessage ?? 'Please try again.'}
          onRetry={onRetry}
        />
      </div>
    );
  }

  if (items.length === 0) {
    return (
      <div className="p-3">
        <DataState
          kind="empty"
          title="You're all caught up"
          detail="New impacts, source changes, and delivery warnings will appear here."
        />
      </div>
    );
  }

  const unread = items.filter((item) => !item.readAt);
  const earlier = items.filter((item) => Boolean(item.readAt));

  function openItem(item: NotificationItem) {
    if (!item.readAt) {
      markRead.mutate(item.id);
    }
    onSelect?.();
  }

  return (
    <div className={cn('divide-y overflow-y-auto', maxHeightClass)}>
      {unread.map((item) => (
        <NotificationRow key={item.id} item={item} unread onOpen={() => openItem(item)} />
      ))}
      {earlier.length > 0 && (
        <>
          <div className="bg-surface-1/60 px-4 py-1.5 font-mono text-[11px] text-muted-foreground uppercase">
            Earlier
          </div>
          {earlier.map((item) => (
            <NotificationRow
              key={item.id}
              item={item}
              unread={false}
              onOpen={() => openItem(item)}
            />
          ))}
        </>
      )}
    </div>
  );
}

function NotificationRow({
  item,
  unread,
  onOpen,
}: {
  item: NotificationItem;
  unread: boolean;
  onOpen: () => void;
}) {
  const Icon = KIND_ICON[item.kind];

  return (
    <Link
      to={notificationHref(item)}
      onClick={onOpen}
      className={cn(
        'flex items-start gap-3 px-4 py-3 text-[13px] transition-colors hover:bg-surface-2',
        !unread && 'text-muted-foreground',
      )}
    >
      <span
        aria-hidden="true"
        className={cn(
          'mt-1.5 size-1.5 shrink-0 rounded-full',
          unread ? 'bg-primary' : 'bg-transparent',
        )}
      />
      <Icon aria-hidden="true" className={cn('mt-0.5 size-4 shrink-0', KIND_TONE[item.kind])} />
      <div className="min-w-0 flex-1">
        <p className={cn('leading-snug', unread && 'text-foreground')}>{item.message}</p>
        <p className="mt-1 font-mono text-[11px] text-subtle">
          <RelativeTime at={item.createdAt} />
        </p>
      </div>
    </Link>
  );
}
