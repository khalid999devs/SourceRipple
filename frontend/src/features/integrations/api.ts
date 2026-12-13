import { queryOptions, useMutation, useQueryClient } from '@tanstack/react-query';
import { toast } from 'sonner';

import { apiRequest } from '@/lib/api/http';

export const WEBHOOK_EVENTS = ['impact.detected', 'source.changed'] as const;
export type WebhookEventType = (typeof WEBHOOK_EVENTS)[number];

export const WEBHOOK_KINDS = ['WEBHOOK', 'SLACK', 'DISCORD'] as const;
export type WebhookKind = (typeof WEBHOOK_KINDS)[number];

export interface WebhookEndpoint {
  id: string;
  projectId: string;
  kind: WebhookKind;
  /** For Slack and Discord a shortened form, because the full address lets anyone post. */
  url: string;
  eventTypes: WebhookEventType[];
  enabled: boolean;
  consecutiveFailures: number;
  createdAt: string;
  secret?: string | null;
}

export type DeliveryState = 'QUEUED' | 'DELIVERING' | 'DELIVERED' | 'RETRYING' | 'FAILED';

export interface WebhookDelivery {
  id: string;
  eventId: string;
  eventType: string;
  changeId: string | null;
  state: DeliveryState;
  attemptCount: number;
  lastResponseCode: number | null;
  lastError: string | null;
  nextAttemptAt: string | null;
  deliveredAt: string | null;
  createdAt: string;
  payload: Record<string, unknown>;
}

export interface WebhookDeliveryPage {
  items: WebhookDelivery[];
  page: number;
  size: number;
  totalItems: number;
  totalPages: number;
}

export interface ApiKeyItem {
  id: string;
  projectId: string;
  name: string;
  prefix: string;
  scopes: 'READ'[];
  createdAt: string;
  lastUsedAt: string | null;
  revokedAt: string | null;
  key?: string | null;
}

export const integrationsKeys = {
  all: ['integrations'] as const,
  webhooks: (projectId: string) => [...integrationsKeys.all, 'webhooks', projectId] as const,
  deliveries: (webhookId: string, page: number, size: number) =>
    [...integrationsKeys.all, 'deliveries', webhookId, page, size] as const,
  apiKeys: (projectId: string) => [...integrationsKeys.all, 'api-keys', projectId] as const,
};

export const projectWebhooksQuery = (projectId: string) =>
  queryOptions({
    queryKey: integrationsKeys.webhooks(projectId),
    enabled: Boolean(projectId),
    queryFn: () =>
      apiRequest<WebhookEndpoint[]>(`/api/v1/projects/${encodeURIComponent(projectId)}/webhooks`),
  });

export const webhookDeliveriesQuery = (webhookId: string, page: number, size = 20) =>
  queryOptions({
    queryKey: integrationsKeys.deliveries(webhookId, page, size),
    enabled: Boolean(webhookId),
    queryFn: () =>
      apiRequest<WebhookDeliveryPage>(
        `/api/v1/webhooks/${encodeURIComponent(webhookId)}/deliveries?page=${page}&size=${size}`,
      ),
  });

export const projectApiKeysQuery = (projectId: string) =>
  queryOptions({
    queryKey: integrationsKeys.apiKeys(projectId),
    enabled: Boolean(projectId),
    queryFn: () =>
      apiRequest<ApiKeyItem[]>(`/api/v1/projects/${encodeURIComponent(projectId)}/api-keys`),
  });

export function kindLabel(kind: WebhookKind): string {
  return kind === 'SLACK' ? 'Slack' : kind === 'DISCORD' ? 'Discord' : 'Webhook';
}

export function useCreateWebhook() {
  const client = useQueryClient();

  return useMutation({
    mutationFn: ({
      projectId,
      kind,
      url,
      eventTypes,
      secret,
    }: {
      projectId: string;
      kind: WebhookKind;
      url: string;
      eventTypes: WebhookEventType[];
      secret?: string;
    }) =>
      apiRequest<WebhookEndpoint>(`/api/v1/projects/${encodeURIComponent(projectId)}/webhooks`, {
        method: 'POST',
        body: secret ? { kind, url, eventTypes, secret } : { kind, url, eventTypes },
      }),
    onSuccess: async (created, variables) => {
      await client.invalidateQueries({ queryKey: integrationsKeys.webhooks(variables.projectId) });
      toast.success(
        created.kind === 'WEBHOOK' ? 'Webhook created' : kindLabel(created.kind) + ' connected',
      );
    },
  });
}

export function useUpdateWebhook() {
  const client = useQueryClient();

  return useMutation({
    mutationFn: ({
      id,
      body,
    }: {
      id: string;
      projectId: string;
      body: { url?: string; eventTypes?: WebhookEventType[]; enabled?: boolean };
    }) =>
      apiRequest<WebhookEndpoint>(`/api/v1/webhooks/${encodeURIComponent(id)}`, {
        method: 'PATCH',
        body,
      }),
    onSuccess: async (updated, variables) => {
      await client.invalidateQueries({ queryKey: integrationsKeys.webhooks(variables.projectId) });
      toast.success(updated.enabled ? 'Webhook updated' : 'Webhook disabled');
    },
  });
}

export function useDeleteWebhook() {
  const client = useQueryClient();

  return useMutation({
    mutationFn: ({ id }: { id: string; projectId: string }) =>
      apiRequest<void>(`/api/v1/webhooks/${encodeURIComponent(id)}`, { method: 'DELETE' }),
    onSuccess: async (_, variables) => {
      await client.invalidateQueries({ queryKey: integrationsKeys.webhooks(variables.projectId) });
      toast.success('Webhook deleted');
    },
  });
}

export function useTestWebhook() {
  const client = useQueryClient();

  return useMutation({
    mutationFn: ({ id }: { id: string }) =>
      apiRequest<WebhookDelivery>(`/api/v1/webhooks/${encodeURIComponent(id)}/test`, {
        method: 'POST',
      }),
    onSuccess: async (delivery, variables) => {
      await client.invalidateQueries({
        queryKey: [...integrationsKeys.all, 'deliveries', variables.id],
      });
      toast.success(
        delivery.state === 'DELIVERED'
          ? 'Test webhook delivered'
          : `Test delivery ${delivery.state.toLowerCase()}`,
      );
    },
  });
}

export function useCreateApiKey() {
  const client = useQueryClient();

  return useMutation({
    mutationFn: ({ projectId, name }: { projectId: string; name: string }) =>
      apiRequest<ApiKeyItem>(`/api/v1/projects/${encodeURIComponent(projectId)}/api-keys`, {
        method: 'POST',
        body: { name, scopes: ['READ'] },
      }),
    onSuccess: async (_, variables) => {
      await client.invalidateQueries({ queryKey: integrationsKeys.apiKeys(variables.projectId) });
      toast.success('API key created');
    },
  });
}

export function useRevokeApiKey() {
  const client = useQueryClient();

  return useMutation({
    mutationFn: ({ id }: { id: string; projectId: string }) =>
      apiRequest<void>(`/api/v1/api-keys/${encodeURIComponent(id)}`, { method: 'DELETE' }),
    onSuccess: async (_, variables) => {
      await client.invalidateQueries({ queryKey: integrationsKeys.apiKeys(variables.projectId) });
      toast.success('API key revoked');
    },
  });
}
