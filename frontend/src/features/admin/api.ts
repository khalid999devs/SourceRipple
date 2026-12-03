import { queryOptions, useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { toast } from 'sonner';

import { features } from '@/app/features';
import { ApiError, networkError, toApiError } from '@/lib/api/api-error';
import { api } from '@/lib/api/client';
import { CSRF_HEADER, csrfToken, needsCsrfToken } from '@/lib/api/csrf';
import type { components } from '@/lib/api/schema';
import { notifyError } from '@/lib/notify';
import type { Role } from '@/lib/roles';

export type AdminUser = components['schemas']['AdminUserResponse'];
export type AdminUserPage = components['schemas']['PageResponseAdminUserResponse'];

export interface AdminStats {
  users: number;
  organizations: number;
  activeWatches: number;
  checksLast24h: number;
  changes: number;
  impacts: number;
  webhookSuccessRate: number | null;
}

export interface AdminMonitorRun {
  id: string;
  sourceId: string;
  url: string;
  organization: string;
  trigger: string;
  outcome: string;
  httpStatus: number | null;
  errorCode: string | null;
  durationMs: number | null;
  bytes: number | null;
  startedAt: string;
  finishedAt: string | null;
}

export interface AdminSourceRow {
  id: string;
  url: string;
  organization: string;
  status: string;
  consecutiveFailures: number;
  lastErrorCode: string | null;
  lastCheckedAt: string | null;
  lastSuccessAt: string | null;
  nextCheckAt: string | null;
  watchCount: number;
}

export interface AdminPageResponse<T> {
  items: T[];
  page: number;
  size: number;
  totalItems: number;
  totalPages: number;
}

export interface DemoFixtureResponse {
  version: 'v1' | 'v2';
}

export interface DemoReceiverEvent {
  eventId: string;
  receivedAt: string;
  signatureValid: boolean;
  verification: string;
}

async function adminRequest<T>(
  path: string,
  options: { method?: 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE'; body?: unknown } = {},
): Promise<T> {
  const method = options.method ?? 'GET';
  const headers = new Headers({ Accept: 'application/json' });
  if (options.body !== undefined) {
    headers.set('Content-Type', 'application/json');
  }
  if (needsCsrfToken(method)) {
    const token = await csrfToken();
    if (token) headers.set(CSRF_HEADER, token);
  }

  let response: Response;
  try {
    response = await fetch(path, {
      method,
      credentials: 'same-origin',
      headers,
      body: options.body !== undefined ? JSON.stringify(options.body) : undefined,
    });
  } catch (error) {
    throw error instanceof ApiError ? error : networkError();
  }

  if (!response.ok) {
    throw await toApiError(response);
  }
  if (response.status === 204) {
    return undefined as T;
  }
  return (await response.json()) as T;
}

export const adminKeys = {
  all: ['admin'] as const,
  users: (q: string, page: number) => [...adminKeys.all, 'users', q, page] as const,
  stats: () => [...adminKeys.all, 'stats'] as const,
  runs: (outcome: string, trigger: string, sourceId: string, page: number) =>
    [...adminKeys.all, 'runs', outcome, trigger, sourceId, page] as const,
  sources: (status: string, page: number) => [...adminKeys.all, 'sources', status, page] as const,
  demoFixture: () => [...adminKeys.all, 'demo-fixture'] as const,
  demoEvents: () => [...adminKeys.all, 'demo-events'] as const,
};

export const adminUsersQuery = (q: string, page: number, size = 20) =>
  queryOptions({
    queryKey: adminKeys.users(q, page),
    queryFn: async () =>
      (
        await api.GET('/api/v1/admin/users', {
          params: { query: { q: q.trim() || undefined, page, size } },
        })
      ).data ?? null,
  });

export function useAdminStats() {
  return useQuery({
    queryKey: adminKeys.stats(),
    queryFn: () => adminRequest<AdminStats>('/api/v1/admin/stats'),
    retry: false,
    enabled: features.adminMonitoring,
  });
}

export function useAdminMonitorRuns(
  outcome: string,
  trigger: string,
  sourceId: string,
  page: number,
  size = 20,
) {
  const search = new URLSearchParams({ page: String(page), size: String(size) });
  if (outcome) search.set('outcome', outcome);
  if (trigger) search.set('trigger', trigger);
  if (sourceId) search.set('sourceId', sourceId);

  return useQuery({
    queryKey: adminKeys.runs(outcome, trigger, sourceId, page),
    queryFn: () =>
      adminRequest<AdminPageResponse<AdminMonitorRun>>(`/api/v1/admin/monitor-runs?${search}`),
    retry: false,
    enabled: features.adminMonitoring,
  });
}

export function useAdminSources(status: string, page: number, size = 20) {
  const search = new URLSearchParams({ page: String(page), size: String(size) });
  if (status) search.set('status', status);

  return useQuery({
    queryKey: adminKeys.sources(status, page),
    queryFn: () =>
      adminRequest<AdminPageResponse<AdminSourceRow>>(`/api/v1/admin/sources?${search}`),
    retry: false,
    enabled: features.adminMonitoring,
  });
}

export function useDemoFixture() {
  return useQuery({
    queryKey: adminKeys.demoFixture(),
    queryFn: () => adminRequest<DemoFixtureResponse>('/api/v1/admin/demo/fixture'),
    retry: false,
  });
}

export function useDemoReceiverEvents(enabled: boolean) {
  return useQuery({
    queryKey: adminKeys.demoEvents(),
    enabled,
    refetchInterval: 15_000,
    queryFn: () => adminRequest<DemoReceiverEvent[]>('/api/v1/admin/demo/receiver/events'),
    retry: false,
  });
}

export function useUpdateUserEnabled() {
  const client = useQueryClient();

  return useMutation({
    mutationFn: async ({ userId, enabled }: { userId: string; enabled: boolean }) =>
      (
        await api.PATCH('/api/v1/admin/users/{userId}', {
          params: { path: { userId } },
          body: { enabled },
        })
      ).data,
    onSuccess: async (updated) => {
      await client.invalidateQueries({ queryKey: adminKeys.all });
      toast.success(updated?.enabled ? 'User enabled' : 'User disabled');
    },
    onError: notifyError,
  });
}

export function useReplaceUserRoles() {
  const client = useQueryClient();

  return useMutation({
    mutationFn: async ({ userId, roles }: { userId: string; roles: Role[] }) =>
      (
        await api.PUT('/api/v1/admin/users/{userId}/roles', {
          params: { path: { userId } },
          body: { roles },
        })
      ).data,
    onSuccess: async () => {
      await client.invalidateQueries({ queryKey: adminKeys.all });
      toast.success('Roles updated');
    },
    onError: notifyError,
  });
}

export function useSwitchDemoFixture() {
  const client = useQueryClient();

  return useMutation({
    mutationFn: (version: 'v1' | 'v2') =>
      adminRequest<DemoFixtureResponse>('/api/v1/admin/demo/fixture', {
        method: 'PUT',
        body: { version },
      }),
    onSuccess: async (data) => {
      await client.invalidateQueries({ queryKey: adminKeys.demoFixture() });
      toast.success(`Demo fixtures switched to ${data.version}`);
    },
    onError: notifyError,
  });
}

export function useAdminWatchPause() {
  const client = useQueryClient();

  return useMutation({
    mutationFn: ({ watchId, pause }: { watchId: string; pause: boolean }) =>
      adminRequest<unknown>(
        `/api/v1/admin/watches/${encodeURIComponent(watchId)}/${pause ? 'pause' : 'resume'}`,
        { method: 'POST' },
      ),
    onSuccess: async (_, variables) => {
      await client.invalidateQueries({ queryKey: adminKeys.all });
      toast.success(variables.pause ? 'Watch paused' : 'Watch resumed');
    },
    onError: notifyError,
  });
}
