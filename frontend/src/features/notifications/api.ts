import { queryOptions, useMutation, useQuery, useQueryClient } from '@tanstack/react-query';

import { apiRequest } from '@/lib/api/http';
import { notifyError } from '@/lib/notify';

export type NotificationKind =
  'IMPACT_DETECTED' | 'SOURCE_CHANGED' | 'SOURCE_FAILING' | 'WEBHOOK_FAILING';

export interface NotificationItem {
  id: string;
  kind: NotificationKind;
  message: string;
  projectId: string | null;
  changeId: string | null;
  impactId: string | null;
  createdAt: string;
  readAt: string | null;
}

export interface NotificationListResponse {
  items: NotificationItem[];
  unreadCount: number;
}

export const notificationsKeys = {
  all: ['notifications'] as const,
  list: () => [...notificationsKeys.all, 'list'] as const,
};

export const notificationsQuery = () =>
  queryOptions({
    queryKey: notificationsKeys.list(),
    queryFn: () => apiRequest<NotificationListResponse>('/api/v1/notifications'),
    refetchInterval: 60_000,
  });

export function useNotifications(enabled = true) {
  return useQuery({ ...notificationsQuery(), enabled });
}

export function useMarkNotificationRead() {
  const client = useQueryClient();

  return useMutation({
    mutationFn: (id: string) =>
      apiRequest<void>(`/api/v1/notifications/${encodeURIComponent(id)}/read`, { method: 'POST' }),
    onSuccess: () => client.invalidateQueries({ queryKey: notificationsKeys.all }),
    onError: notifyError,
  });
}

export function useMarkAllNotificationsRead() {
  const client = useQueryClient();

  return useMutation({
    mutationFn: () => apiRequest<void>('/api/v1/notifications/read-all', { method: 'POST' }),
    onSuccess: () => client.invalidateQueries({ queryKey: notificationsKeys.all }),
    onError: notifyError,
  });
}

export function notificationHref(item: NotificationItem): string {
  if (item.impactId) {
    return `/app/impacts?selected=${encodeURIComponent(item.impactId)}`;
  }
  if (item.changeId) {
    return `/app/changes/${encodeURIComponent(item.changeId)}`;
  }
  if (item.kind === 'WEBHOOK_FAILING') {
    const query = item.projectId
      ? `?tab=webhooks&project=${encodeURIComponent(item.projectId)}`
      : '?tab=webhooks';
    return `/app/integrations${query}`;
  }
  if (item.kind === 'SOURCE_FAILING') {
    return item.projectId
      ? `/app/watches?project=${encodeURIComponent(item.projectId)}`
      : '/app/watches';
  }
  return '/app/notifications';
}
