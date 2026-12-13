import { useQuery } from '@tanstack/react-query';
import type { ColumnDef } from '@tanstack/react-table';
import { Pause, Play, Plus, Send, Trash2 } from 'lucide-react';
import { useState } from 'react';
import { Link } from 'react-router';

import { features } from '@/app/features';
import { CopyButton } from '@/components/shared/data/CopyButton';
import { DataState } from '@/components/shared/data/DataState';
import { DataTable } from '@/components/shared/data/DataTable';
import { RelativeTime } from '@/components/shared/data/RelativeTime';
import { RoleGate } from '@/components/shared/data/RoleGate';
import { StatusBadge } from '@/components/shared/data/StatusBadge';
import { Badge } from '@/components/ui/display/badge';
import { Button } from '@/components/ui/form/button';
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/overlay/dialog';
import type { Role } from '@/lib/roles';
import { cn } from '@/lib/utils';

import {
  kindLabel,
  useDeleteWebhook,
  useTestWebhook,
  useUpdateWebhook,
  type WebhookDelivery,
  type WebhookEndpoint,
  webhookDeliveriesQuery,
} from '../api';
import { DeliverySheet } from './DeliverySheet';
import { WebhookCreateDialog, WebhookSecretDialog } from './WebhookDialog';

const SAMPLE_PAYLOAD = `{
  "eventId": "evt_01J9...",
  "type": "impact.detected",
  "projectId": "<project-uuid>",
  "sourceId": "<source-uuid>",
  "changeId": "<change-uuid>",
  "occurredAt": "2026-12-03T12:00:00Z",
  "evidenceUrl": "https://app.sourceripple.io/api/v1/changes/<change-uuid>"
}`;

const VERIFY_SNIPPET = `import crypto from 'node:crypto';

const expected =
  'v1=' +
  crypto
    .createHmac('sha256', process.env.SOURCERIPPLE_WEBHOOK_SECRET)
    .update(req.headers['x-sr-timestamp'] + '.' + rawBody)
    .digest('hex');`;

interface ProjectOption {
  id: string;
  name: string;
}

interface WebhooksTabProps {
  projects: ProjectOption[];
  selectedProjectId: string;
  webhooks: WebhookEndpoint[];
  isLoading: boolean;
  isError: boolean;
  errorMessage?: string;
  onRetry: () => void;
  roles: readonly Role[] | undefined;
  selectedDeliveryId: string | null;
  onSelectDelivery: (deliveryId?: string) => void;
}

export function WebhooksTab({
  projects,
  selectedProjectId,
  webhooks,
  isLoading,
  isError,
  errorMessage,
  onRetry,
  roles,
  selectedDeliveryId,
  onSelectDelivery,
}: WebhooksTabProps) {
  const [chosenWebhookId, setChosenWebhookId] = useState<string>('');
  const [pagination, setPagination] = useState({ webhookId: '', page: 0 });
  const [createOpen, setCreateOpen] = useState(false);
  const [createdSecret, setCreatedSecret] = useState<WebhookEndpoint | null>(null);
  const [confirmDelete, setConfirmDelete] = useState<WebhookEndpoint | null>(null);

  const updateWebhook = useUpdateWebhook();
  const deleteWebhook = useDeleteWebhook();
  const testWebhook = useTestWebhook();

  const activeWebhook = webhooks.find((item) => item.id === chosenWebhookId) ?? webhooks[0] ?? null;
  const activeWebhookId = activeWebhook?.id ?? '';
  const deliveryPage = pagination.webhookId === activeWebhookId ? pagination.page : 0;

  const deliveries = useQuery(webhookDeliveriesQuery(activeWebhookId, deliveryPage, 20));
  const deliveryRows = deliveries.data?.items ?? [];
  const selectedIndex = deliveryRows.findIndex((row) => row.id === selectedDeliveryId);
  const selectedDelivery = selectedIndex >= 0 ? deliveryRows[selectedIndex] : null;

  const projectNames = new Map(projects.map((item) => [item.id, item.name]));

  const columns: ColumnDef<WebhookDelivery>[] = [
    {
      id: 'state',
      header: 'Status',
      cell: ({ row }) => (
        <span className={cn(row.original.state === 'RETRYING' && 'animate-pulse')}>
          <StatusBadge status={row.original.state} />
        </span>
      ),
    },
    {
      id: 'event',
      header: 'Event',
      cell: ({ row }) => (
        <button
          type="button"
          onClick={() => onSelectDelivery(row.original.id)}
          className="text-left hover:text-primary"
        >
          <span className="block font-mono text-xs">{row.original.eventType}</span>
          <span className="block font-mono text-[11px] text-muted-foreground">
            {row.original.eventId}
          </span>
        </button>
      ),
    },
    {
      id: 'attempt',
      header: 'Attempt',
      cell: ({ row }) => <span className="font-mono text-xs">{row.original.attemptCount}</span>,
    },
    {
      id: 'http',
      header: 'HTTP',
      cell: ({ row }) => {
        const code = row.original.lastResponseCode;
        return (
          <span
            className={cn(
              'font-mono text-xs',
              code !== null && code >= 400 ? 'text-rose' : 'text-muted-foreground',
            )}
          >
            {code ?? '—'}
          </span>
        );
      },
    },
    {
      id: 'time',
      header: 'Time',
      cell: ({ row }) => (
        <span className="text-xs">
          <RelativeTime at={row.original.deliveredAt ?? row.original.createdAt} />
        </span>
      ),
    },
  ];

  if (isLoading) {
    return <DataState kind="loading" />;
  }

  if (isError) {
    return (
      <DataState
        kind="error"
        title="Could not load webhooks"
        detail={errorMessage ?? 'Please try again.'}
        onRetry={onRetry}
      />
    );
  }

  if (projects.length === 0) {
    return (
      <DataState
        kind="empty"
        title="Create a project first"
        detail="Webhooks belong to a project and notify subscribers when its sources change."
        action={
          <Button asChild size="sm">
            <Link to="/app/projects">Go to projects</Link>
          </Button>
        }
      />
    );
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h2 className="text-[15px] font-semibold">Webhook endpoints</h2>
          <p className="text-xs text-muted-foreground">
            HMAC-signed outbox deliveries with automatic retries.
          </p>
        </div>
        <div className="flex items-center gap-2">
          {features.webhookTestPing && activeWebhook && (
            <RoleGate role="MAINTAINER" roles={roles} explain>
              <Button
                type="button"
                variant="outline"
                size="sm"
                disabled={testWebhook.isPending}
                onClick={() => testWebhook.mutate({ id: activeWebhook.id })}
              >
                <Send aria-hidden="true" />
                {testWebhook.isPending ? 'Sending…' : 'Send test'}
              </Button>
            </RoleGate>
          )}
          <RoleGate role="MAINTAINER" roles={roles} explain>
            <Button type="button" size="sm" onClick={() => setCreateOpen(true)}>
              <Plus aria-hidden="true" />
              Add webhook
            </Button>
          </RoleGate>
        </div>
      </div>

      {webhooks.length === 0 ? (
        <DataState
          kind="empty"
          title="No webhooks configured"
          detail="Add a webhook endpoint to push signed impact.detected and source.changed events to CI or custom receivers, or post each impact to a Slack or Discord channel."
          action={
            <RoleGate role="MAINTAINER" roles={roles}>
              <Button type="button" size="sm" onClick={() => setCreateOpen(true)}>
                <Plus aria-hidden="true" />
                Add webhook
              </Button>
            </RoleGate>
          }
        />
      ) : (
        <>
          <div className="grid gap-3">
            {webhooks.map((hook) => {
              const selected = activeWebhook?.id === hook.id;
              return (
                <div
                  key={hook.id}
                  className={cn(
                    'flex flex-wrap items-center justify-between gap-4 rounded-xl border bg-card p-4 transition-colors',
                    selected && 'border-primary/50',
                  )}
                >
                  <button
                    type="button"
                    onClick={() => {
                      setChosenWebhookId(hook.id);
                      setPagination({ webhookId: hook.id, page: 0 });
                      onSelectDelivery(undefined);
                    }}
                    className="min-w-0 flex-1 text-left"
                  >
                    <div className="flex flex-wrap items-center gap-2">
                      <StatusBadge status={hook.enabled ? 'ACTIVE' : 'INACTIVE'} />
                      {hook.kind !== 'WEBHOOK' && (
                        <Badge variant="tag">{kindLabel(hook.kind)}</Badge>
                      )}
                      <span className="truncate font-mono text-xs">{hook.url}</span>
                      {projectNames.has(hook.projectId) && (
                        <Badge variant="tag">{projectNames.get(hook.projectId)}</Badge>
                      )}
                    </div>
                    <div className="mt-2 flex flex-wrap items-center gap-2 text-xs text-muted-foreground">
                      {hook.eventTypes.map((eventType) => (
                        <Badge key={eventType} variant="tag">
                          {eventType}
                        </Badge>
                      ))}
                      <span>· Created</span>
                      <RelativeTime at={hook.createdAt} />
                      {hook.consecutiveFailures > 0 && (
                        <span className="font-mono text-rose">
                          · {hook.consecutiveFailures} consecutive failure
                          {hook.consecutiveFailures === 1 ? '' : 's'}
                        </span>
                      )}
                    </div>
                  </button>

                  <div className="flex items-center gap-1.5">
                    <RoleGate role="MAINTAINER" roles={roles} explain>
                      <Button
                        type="button"
                        variant="ghost"
                        size="sm"
                        disabled={updateWebhook.isPending}
                        onClick={() =>
                          updateWebhook.mutate({
                            id: hook.id,
                            projectId: hook.projectId,
                            body: { enabled: !hook.enabled },
                          })
                        }
                      >
                        {hook.enabled ? (
                          <>
                            <Pause aria-hidden="true" />
                            Disable
                          </>
                        ) : (
                          <>
                            <Play aria-hidden="true" />
                            Enable
                          </>
                        )}
                      </Button>
                    </RoleGate>
                    <RoleGate role="MAINTAINER" roles={roles} explain>
                      <Button
                        type="button"
                        variant="ghost"
                        size="icon"
                        aria-label="Delete webhook"
                        onClick={() => setConfirmDelete(hook)}
                      >
                        <Trash2 aria-hidden="true" className="text-rose" />
                      </Button>
                    </RoleGate>
                  </div>
                </div>
              );
            })}
          </div>

          {activeWebhook && (
            <section className="space-y-3">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <h3 className="text-sm font-semibold">
                  Recent deliveries{' '}
                  <span className="font-mono text-xs font-normal text-muted-foreground">
                    · {activeWebhook.url}
                  </span>
                </h3>
              </div>

              {deliveries.isLoading ? (
                <DataState kind="loading" />
              ) : deliveries.isError ? (
                <DataState
                  kind="error"
                  title="Could not load deliveries"
                  detail={
                    deliveries.error instanceof Error
                      ? deliveries.error.message
                      : 'Please try again.'
                  }
                  onRetry={() => void deliveries.refetch()}
                />
              ) : (
                <DataTable
                  rows={deliveryRows}
                  columns={columns}
                  rowId={(row) => row.id}
                  page={deliveryPage}
                  size={20}
                  totalItems={deliveries.data?.totalItems ?? 0}
                  onPageChange={(nextPage) =>
                    setPagination({ webhookId: activeWebhookId, page: nextPage })
                  }
                  label="Webhook deliveries"
                  selected={selectedDeliveryId ?? undefined}
                  empty={
                    <DataState
                      kind="empty"
                      title="No deliveries yet"
                      detail={
                        features.webhookTestPing
                          ? 'Send a test webhook or wait for a monitored source change to queue an outbox delivery.'
                          : 'Deliveries appear here when a monitored source change creates an impact.'
                      }
                    />
                  }
                />
              )}
            </section>
          )}
        </>
      )}

      <div className="grid gap-4 lg:grid-cols-2">
        <section className="rounded-xl border bg-card p-4">
          <div className="flex items-center justify-between gap-2">
            <h3 className="text-sm font-semibold">Payload schema</h3>
            <CopyButton value={SAMPLE_PAYLOAD} label="Copy sample payload" />
          </div>
          <pre className="mt-3 overflow-x-auto rounded-lg border bg-background p-3 font-mono text-xs leading-relaxed text-muted-foreground">
            {SAMPLE_PAYLOAD}
          </pre>
        </section>

        <section className="rounded-xl border bg-card p-4">
          <div className="flex items-center justify-between gap-2">
            <h3 className="text-sm font-semibold">Signature verification</h3>
            <CopyButton value={VERIFY_SNIPPET} label="Copy verification snippet" />
          </div>
          <p className="mt-1 text-xs text-muted-foreground">
            Each request signs{' '}
            <code className="font-mono">X-SR-Timestamp + &quot;.&quot; + body</code> and sends{' '}
            <code className="font-mono">X-SR-Signature: v1=&lt;hex&gt;</code>.
          </p>
          <pre className="mt-3 overflow-x-auto rounded-lg border bg-background p-3 font-mono text-xs leading-relaxed text-muted-foreground">
            {VERIFY_SNIPPET}
          </pre>
        </section>
      </div>

      {selectedDelivery &&
        (() => {
          const previousRow = selectedIndex > 0 ? deliveryRows[selectedIndex - 1] : undefined;
          const nextRow =
            selectedIndex < deliveryRows.length - 1 ? deliveryRows[selectedIndex + 1] : undefined;
          return (
            <DeliverySheet
              delivery={selectedDelivery}
              webhook={activeWebhook ?? undefined}
              close={() => onSelectDelivery(undefined)}
              previous={previousRow ? () => onSelectDelivery(previousRow.id) : undefined}
              next={nextRow ? () => onSelectDelivery(nextRow.id) : undefined}
            />
          );
        })()}

      <WebhookCreateDialog
        open={createOpen}
        onOpenChange={setCreateOpen}
        projects={projects}
        defaultProjectId={selectedProjectId || projects[0]?.id || ''}
        onCreated={setCreatedSecret}
      />

      <WebhookSecretDialog webhook={createdSecret} onClose={() => setCreatedSecret(null)} />

      <Dialog
        open={Boolean(confirmDelete)}
        onOpenChange={(open) => !open && setConfirmDelete(null)}
      >
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Delete webhook?</DialogTitle>
            <DialogDescription>
              Deliveries to <span className="font-mono">{confirmDelete?.url}</span> will stop
              immediately and delivery logs for this endpoint will be removed.
            </DialogDescription>
          </DialogHeader>
          <DialogFooter>
            <Button type="button" variant="ghost" onClick={() => setConfirmDelete(null)}>
              Cancel
            </Button>
            <Button
              type="button"
              variant="destructive"
              disabled={deleteWebhook.isPending || !confirmDelete}
              onClick={() => {
                if (!confirmDelete) return;
                deleteWebhook.mutate(
                  { id: confirmDelete.id, projectId: confirmDelete.projectId },
                  { onSuccess: () => setConfirmDelete(null) },
                );
              }}
            >
              {deleteWebhook.isPending ? 'Deleting…' : 'Delete webhook'}
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </div>
  );
}
